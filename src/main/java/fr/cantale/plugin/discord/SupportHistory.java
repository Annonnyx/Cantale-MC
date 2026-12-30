package fr.cantale.plugin.discord;

import java.sql.*;
import static fr.cantale.plugin.discord.BotStore.update;

/** Historique restreint. Aucun contenu de conversation ou de ticket. */
public final class SupportHistory {
    private SupportHistory() {}

    public static void initialize(Connection db) throws SQLException {
        try (var s = db.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS bot_history(
                    event_id VARCHAR(100) PRIMARY KEY, guild_id VARCHAR(24) NOT NULL, subject VARCHAR(80) NOT NULL,
                    source_kind VARCHAR(20) NOT NULL, actor VARCHAR(80) NOT NULL, operation VARCHAR(64) NOT NULL,
                    reason VARCHAR(500) NOT NULL, outcome VARCHAR(64) NOT NULL, created_ms BIGINT NOT NULL)
                """);
            try {
                s.execute("CREATE INDEX bot_subject_time ON bot_history(guild_id,subject,created_ms)");
            } catch (SQLException e) {
                if (e.getErrorCode()!=1061 && !e.getMessage().contains("already exists")) throw e;
            }
        }
    }

    public record Entry(String id, String guild, String subject, String source, String actor,
                        String action, String reason, String result, long timestamp) {
        public boolean append(Connection db) throws SQLException {
            String safe = reason == null ? "" : reason.replaceAll("[\\p{Cntrl}]+"," ");
            try {
                return update(db, "INSERT INTO bot_history(event_id,guild_id,subject,source_kind,actor,operation,reason,outcome,created_ms) VALUES(?,?,?,?,?,?,?,?,?)",
                        id,guild,subject,source,actor,action,safe.substring(0,Math.min(500,safe.length())),result,timestamp)==1;
            } catch (SQLException e) {
                if (BotStore.duplicate(e)) return false;
                throw e;
            }
        }
    }

    public static int autoCount(Connection db, String guild, String subject, long now) throws SQLException {
        try (var stmt = db.prepareStatement("""
                SELECT COUNT(*) FROM bot_history WHERE guild_id=? AND subject=? AND source_kind='AUTO'
                AND created_ms>? AND outcome<>'Échec'
                """)) {
            stmt.setString(1,guild);
            stmt.setString(2,subject);
            stmt.setLong(3,now-86_400_000);
            try (var rs = stmt.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    public static void result(Connection db, String id, String action, String outcome) throws SQLException {
        update(db,"UPDATE bot_history SET operation=?,outcome=? WHERE event_id=?",action,outcome,id);
    }

    public static String recent(Connection db, String guild, String subject, boolean ticket) throws SQLException {
        try (var stmt = db.prepareStatement("""
                SELECT source_kind,actor,operation,reason,outcome,created_ms FROM bot_history
                WHERE guild_id=? AND subject=? AND (source_kind='TICKET')=?
                ORDER BY created_ms DESC,event_id DESC LIMIT 10
                """)) {
            stmt.setString(1,guild);
            stmt.setString(2,subject);
            stmt.setInt(3,ticket?1:0);
            StringBuilder history = new StringBuilder();
            try (var rs=stmt.executeQuery()) {
                while(rs.next()) {
                    String reason = rs.getString(4);
                    history.append("<t:").append(rs.getLong(6)/1000).append(":f> · ")
                            .append(rs.getString(1)).append(" · ").append(rs.getString(3))
                            .append(" · ").append(rs.getString(5)).append(" · ").append(rs.getString(2))
                            .append("\n").append(reason,0,Math.min(reason.length(),175)).append("\n");
                }
            }
            return history.isEmpty() ? "Aucune mesure enregistrée." : history.substring(0,Math.min(4000,history.length()));
        }
    }
}
