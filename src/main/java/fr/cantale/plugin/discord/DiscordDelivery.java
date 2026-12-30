package fr.cantale.plugin.discord;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.util.LinkedHashMap;

/** Un identifiant de message Discord ne donne droit qu'à une livraison par destination. */
public final class DiscordDelivery {
    private final Clock clock;
    private final LinkedHashMap<Long, Long> seen = new LinkedHashMap<>();
    public DiscordDelivery(Clock clock) { this.clock = clock; }

    public synchronized boolean accept(long id) {
        long now = clock.millis();
        while (!seen.isEmpty() && seen.firstEntry().getValue() <= now) seen.pollFirstEntry();
        if (seen.containsKey(id)) return false;
        if (seen.size() >= 8192) seen.pollFirstEntry();
        seen.put(id, now + 300_000);
        return true;
    }

    public static void initialize(Connection conn) throws SQLException {
        try (var stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS discord_delivery (
                        event_key VARCHAR(64) PRIMARY KEY,
                        expires_ms BIGINT NOT NULL
                    )
                    """);
        }
    }

    public static boolean claim(Connection conn, long messageId, long now) throws SQLException {
        if (conn == null) throw new SQLException("Connexion indisponible");
        try (var stmt = conn.prepareStatement("INSERT INTO discord_delivery (event_key,expires_ms) VALUES (?,?)")) {
            stmt.setString(1, "message/" + messageId);
            stmt.setLong(2, now + 300_000);
            return stmt.executeUpdate() == 1;
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062 || ex.getErrorCode() == 19) return false;
            throw ex;
        }
    }

    public static void purgeExpired(Connection conn, long now) throws SQLException {
        try (var stmt = conn.prepareStatement("DELETE FROM discord_delivery WHERE expires_ms <= ?")) {
            stmt.setLong(1, now);
            stmt.executeUpdate();
        }
    }

    public static void saveRaid(Connection conn, boolean sqlite, long guild, long until) throws SQLException {
        String sql = "INSERT INTO discord_delivery (event_key,expires_ms) VALUES (?,?) " +
                (sqlite ? "ON CONFLICT(event_key) DO UPDATE SET expires_ms=MAX(expires_ms,excluded.expires_ms)"
                        : "ON DUPLICATE KEY UPDATE expires_ms=GREATEST(expires_ms,?)");
        try (var stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "raid/" + guild);
            stmt.setLong(2, until);
            if (!sqlite) stmt.setLong(3, until);
            stmt.executeUpdate();
        }
    }

    public static long raidUntil(Connection conn, long guild) throws SQLException {
        try (var stmt = conn.prepareStatement("SELECT expires_ms FROM discord_delivery WHERE event_key=?")) {
            stmt.setString(1, "raid/" + guild);
            try (var rs = stmt.executeQuery()) { return rs.next() ? rs.getLong(1) : 0L; }
        }
    }
}
