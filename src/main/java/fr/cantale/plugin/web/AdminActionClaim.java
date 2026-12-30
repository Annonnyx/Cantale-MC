package fr.cantale.plugin.web;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Un message admin Redis est livré à chaque nœud. La ligne {@code pending} ne passe
 * en {@code processing} qu'une fois : le second nœud ne rejoue pas le crédit.
 */
public final class AdminActionClaim {

    public static final String CLAIM_SQL =
            "UPDATE web_admin_actions SET status = 'processing' WHERE id = ? AND status = 'pending'";

    public static final String CHAT_CLAIM_SQL =
            "UPDATE web_chat_outbox SET status = 'processing' WHERE id = ? AND status = 'pending'";

    private AdminActionClaim() {
    }

    public static boolean claim(Connection conn, long id) throws SQLException {
        return update(conn, CLAIM_SQL, id);
    }

    /** Redis signale l'identifiant. Seule la ligne validée par le site fournit les paramètres. */
    static RedisBridgeMessages.Admin reserve(Connection conn, long id) throws SQLException {
        if (conn == null || id <= 0) return null;
        if (!conn.getAutoCommit()) throw new SQLException("Transaction admin déjà ouverte");
        conn.setAutoCommit(false);
        try {
            if (!claim(conn, id)) {
                conn.rollback();
                return null;
            }
            RedisBridgeMessages.Admin action;
            try (PreparedStatement ps = conn.prepareStatement("""
                    SELECT type, target_uuid, target_name, payload, actor_discord_id
                    FROM web_admin_actions WHERE id = ?
                    """)) {
                ps.setLong(1, id);
                try (var row = ps.executeQuery()) {
                    if (!row.next()) throw new SQLException("Action réservée introuvable");
                    action = new RedisBridgeMessages.Admin(id, row.getString(1), row.getString(2),
                            row.getString(3), row.getString(4), row.getString(5), null);
                }
            }
            conn.commit();
            return action;
        } catch (SQLException | RuntimeException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    public static boolean claimChatArchive(Connection conn, long id) throws SQLException {
        return update(conn, CHAT_CLAIM_SQL, id);
    }

    private static boolean update(Connection conn, String sql, long id) throws SQLException {
        if (conn == null || id <= 0) {
            return false;
        }
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        }
    }
}
