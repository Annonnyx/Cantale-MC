package fr.cantale.plugin.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

/** Un reçu n'est visible qu'après validation du débit ET du crédit. */
public final class DiscordPaymentRepository {
    private DiscordPaymentRepository() {}

    public enum Status { PAID, REPLAY, INVALID, UNLINKED, UNKNOWN, SELF, INSUFFICIENT }
    public record Payment(Status status, UUID recipient) {}

    public static void initialize(Connection conn) throws SQLException {
        try (var stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS discord_payments (
                        interaction_id VARCHAR(32) PRIMARY KEY,
                        sender_uuid VARCHAR(36) NOT NULL,
                        recipient_uuid VARCHAR(36) NOT NULL,
                        amount DOUBLE NOT NULL,
                        created_ms BIGINT NOT NULL
                    )
                    """);
        }
    }

    public static boolean committed(Connection conn, String id) throws SQLException {
        if (conn == null) throw new SQLException("Connexion indisponible");
        try (var ps = conn.prepareStatement("SELECT 1 FROM discord_payments WHERE interaction_id=?")) {
            ps.setString(1, id);
            try (var rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public static Payment pay(Connection conn, String id, String discord, String target, double amount,
                              boolean sqlite) throws SQLException {
        if (!Double.isFinite(amount) || amount <= 0 || id == null || id.isBlank())
            return new Payment(Status.INVALID, null);
        if (committed(conn, id)) return new Payment(Status.REPLAY, null);
        try {
            return SqlTransaction.execute(conn, () -> {
                UUID from;
                String lookup = "SELECT uuid FROM discord_links WHERE discord_id=?" + (sqlite ? "" : " FOR UPDATE");
                try (var ps = conn.prepareStatement(lookup)) {
                    ps.setString(1, discord);
                    try (var rs = ps.executeQuery()) {
                        if (!rs.next()) return new Payment(Status.UNLINKED, null);
                        from = UUID.fromString(rs.getString(1));
                    }
                }
                UUID to;
                try (var ps = conn.prepareStatement("SELECT uuid FROM players WHERE LOWER(username)=LOWER(?) LIMIT 2")) {
                    ps.setString(1, target);
                    try (var rs = ps.executeQuery()) {
                        if (!rs.next()) return new Payment(Status.UNKNOWN, null);
                        to = UUID.fromString(rs.getString(1));
                        if (rs.next()) return new Payment(Status.UNKNOWN, null);
                    }
                }
                if (from.equals(to)) return new Payment(Status.SELF, null);
                if (committed(conn, id)) return new Payment(Status.REPLAY, null);
                if (!PlayerBalanceRepository.transfer(conn, from, to, amount))
                    return new Payment(Status.INSUFFICIENT, null);
                try (var ps = conn.prepareStatement("""
                        INSERT INTO discord_payments (interaction_id,sender_uuid,recipient_uuid,amount,created_ms)
                        VALUES (?,?,?,?,?)
                        """)) {
                    ps.setString(1, id);
                    ps.setString(2, from.toString());
                    ps.setString(3, to.toString());
                    ps.setDouble(4, amount);
                    ps.setLong(5, System.currentTimeMillis());
                    if (ps.executeUpdate() != 1) throw new SQLException("Reçu absent");
                }
                return new Payment(Status.PAID, to);
            });
        } catch (SQLException error) {
            if (conn.getAutoCommit() && committed(conn, id)) return new Payment(Status.REPLAY, null);
            throw error;
        }
    }
}
