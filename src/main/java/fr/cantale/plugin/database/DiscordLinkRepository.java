package fr.cantale.plugin.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Une seule association par joueur et par compte Discord. Les codes ne sont jamais journalisés. */
public final class DiscordLinkRepository {
    public record Account(String id, String username, String displayName) {}
    public record Previous(String uuid, String discord) {}
    public enum Status { LINKED, INVALID, CONFLICT }
    public record Result(Status status, UUID player) {}

    private DiscordLinkRepository() {}

    public static Result redeem(Connection conn, boolean sqlite, Account account, String code,
                                String pseudo, String prefix, Clock clock) throws SQLException {
        var invalid = new Result(Status.INVALID, null);
        return SqlTransaction.execute(conn, () -> {
            String uuid;
            String lock = sqlite ? "" : " FOR UPDATE";
            try (var stmt = conn.prepareStatement(
                    "SELECT uuid, player_name FROM link_codes WHERE code=? AND used=0 AND expires_at>?" + lock)) {
                stmt.setString(1, code);
                stmt.setLong(2, clock.instant().getEpochSecond());
                try (var rs = stmt.executeQuery()) {
                    if (!rs.next()) return invalid;
                    String stored = rs.getString("player_name");
                    if (stored == null || stored.isBlank() || pseudo == null || pseudo.isBlank()) return invalid;
                    String stripped = !prefix.isEmpty() && stored.startsWith(prefix)
                            ? stored.substring(prefix.length()) : stored.startsWith(".") ? stored.substring(1) : stored;
                    if (!stored.equalsIgnoreCase(pseudo) && !stripped.equalsIgnoreCase(pseudo)) return invalid;
                    uuid = rs.getString("uuid");
                }
            }
            UUID player = UUID.fromString(uuid);
            lockPlayer(conn, sqlite, uuid);
            if (!existing(conn, uuid, account.id()).isEmpty()) return new Result(Status.CONFLICT, null);
            long now = clock.instant().getEpochSecond();
            try (var stmt = conn.prepareStatement(
                    "UPDATE link_codes SET used=1 WHERE code=? AND uuid=? AND used=0 AND expires_at>?")) {
                stmt.setString(1, code);
                stmt.setString(2, uuid);
                stmt.setLong(3, now);
                if (stmt.executeUpdate() != 1) return invalid;
            }
            insert(conn, uuid, account, now);
            return new Result(Status.LINKED, player);
        });
    }

    /** Exclusivement après contrôle administrateur dans les commandes. */
    public static List<Previous> replace(Connection conn, boolean sqlite, String uuid,
                                         Account account, Clock clock) throws SQLException {
        return SqlTransaction.execute(conn, () -> {
            lockPlayer(conn, sqlite, uuid);
            var conflicts = existing(conn, uuid, account.id());
            try (var stmt = conn.prepareStatement("UPDATE link_codes SET used=1 WHERE uuid=? AND used=0")) {
                stmt.setString(1, uuid);
                stmt.executeUpdate();
            }
            try (var stmt = conn.prepareStatement("DELETE FROM discord_links WHERE uuid=? OR discord_id=?")) {
                stmt.setString(1, uuid);
                stmt.setString(2, account.id());
                stmt.executeUpdate();
            }
            for (var link : conflicts) {
                if (!link.discord().equals(account.id()))
                    fr.cantale.plugin.discord.RoleCleanup.enqueue(conn, link.discord());
            }
            insert(conn, uuid, account, clock.instant().getEpochSecond());
            return conflicts;
        });
    }

    // Sur MySQL, deux codes distincts du même joueur doivent attendre le même verrou.
    // Sur SQLite, une seule écriture est admise. Une lecture obsolète ne peut être promue.
    private static void lockPlayer(Connection conn, boolean sqlite, String uuid) throws SQLException {
        try (var stmt = conn.prepareStatement("SELECT uuid FROM players WHERE uuid=?" + (sqlite ? "" : " FOR UPDATE"))) {
            stmt.setString(1, uuid);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next()) throw new SQLException("Joueur inconnu");
            }
        }
    }

    private static List<Previous> existing(Connection conn, String uuid, String discord) throws SQLException {
        List<Previous> links = new ArrayList<>();
        try (var stmt = conn.prepareStatement("SELECT uuid,discord_id FROM discord_links WHERE uuid=? OR discord_id=?")) {
            stmt.setString(1, uuid);
            stmt.setString(2, discord);
            try (var rs = stmt.executeQuery()) {
                while (rs.next()) links.add(new Previous(rs.getString(1), rs.getString(2)));
            }
        }
        return links;
    }

    private static void insert(Connection conn, String uuid, Account account, long now) throws SQLException {
        try (var stmt = conn.prepareStatement("""
                INSERT INTO discord_links (discord_id,uuid,linked_at,discord_username,discord_display_name)
                VALUES (?,?,?,?,?)
                """)) {
            stmt.setString(1, account.id());
            stmt.setString(2, uuid);
            stmt.setLong(3, now);
            stmt.setString(4, account.username());
            stmt.setString(5, account.displayName());
            if (stmt.executeUpdate() != 1) throw new SQLException("Liaison non enregistrée");
            fr.cantale.plugin.discord.RoleCleanup.cancel(conn, account.id());
        }
    }
}
