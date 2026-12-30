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
                s.execute("CREATE INDEX bot_guild_time ON bot_history(guild_id,created_ms)");
            } catch (SQLException e) {
                if (e.getErrorCode()!=1061 && !e.getMessage().contains("already exists")) throw e;
            }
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

    public record Summary(long automatic, long manual, long game, long confirmed,
                          long pending, long failed, long members, long tickets) {
        public String describe(int days) {
            return "**Modération · " + days + " j glissants**\n"
                    + "Discord · " + automatic + " automatiques et " + manual + " manuelles\n"
                    + "Confirmées **" + confirmed + "** · en attente **" + pending
                    + "** · en échec ou non confirmées **" + failed + "**\n"
                    + "Minecraft · " + game + " mesures relayées (comptes liés)\n"
                    + "Membres concernés · " + members + " · Tickets avec activité enregistrée · " + tickets
                    + "\nDétail avec `/infractions` · Réglages avec `/modconfig`";
        }
    }

    public static Summary summary(Connection db, String guild, int days, long now) throws SQLException {
        if (days < 1 || days > 30) throw new IllegalArgumentException("Période invalide");
        try (var stmt = db.prepareStatement("""
                SELECT COUNT(CASE WHEN source_kind='AUTO' THEN 1 END),
                       COUNT(CASE WHEN source_kind='DISCORD' THEN 1 END),
                       COUNT(CASE WHEN source_kind='MINECRAFT' THEN 1 END),
                       COUNT(CASE WHEN source_kind IN ('DISCORD','AUTO') AND outcome='Confirmé' THEN 1 END),
                       COUNT(CASE WHEN source_kind IN ('DISCORD','AUTO') AND outcome='En attente' THEN 1 END),
                       COUNT(DISTINCT CASE WHEN source_kind IN ('DISCORD','AUTO','MINECRAFT') THEN subject END),
                       COUNT(DISTINCT CASE WHEN source_kind='TICKET' THEN subject END)
                FROM bot_history WHERE guild_id=? AND created_ms>? AND created_ms<=?
                """)) {
            stmt.setString(1, guild);
            stmt.setLong(2, now - days * 86_400_000L);
            stmt.setLong(3, now);
            try (var row = stmt.executeQuery()) {
                row.next();
                long auto = row.getLong(1), manual = row.getLong(2);
                long confirmed = row.getLong(4), pending = row.getLong(5);
                return new Summary(auto, manual, row.getLong(3), confirmed, pending,
                        auto + manual - confirmed - pending, row.getLong(6), row.getLong(7));
            }
        }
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
