package fr.cantale.plugin.discord;

import fr.cantale.plugin.database.SqlTransaction;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

/** Compteurs journaliers. Aucun texte, identifiant de salon, enregistrement ou réponse de quiz. */
final class ActivityStore {
    static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    record Key(String member, LocalDate day) {}
    record Counts(long messages, long voiceMs, long attempts, long correct) {
        Counts plus(Counts other) {
            return new Counts(messages + other.messages, voiceMs + other.voiceMs,
                    attempts + other.attempts, correct + other.correct);
        }
    }

    static LocalDate day(long time) {
        return Instant.ofEpochMilli(time).atZone(PARIS).toLocalDate();
    }

    static void initialize(Connection db) throws SQLException {
        try (var stmt = db.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS discord_activity_daily (
                        guild_id VARCHAR(24) NOT NULL, activity_day DATE NOT NULL, member_id VARCHAR(24) NOT NULL,
                        messages BIGINT NOT NULL, voice_ms BIGINT NOT NULL,
                        attempts BIGINT NOT NULL, correct BIGINT NOT NULL,
                        PRIMARY KEY (guild_id,activity_day,member_id))
                    """);
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS discord_activity_status (
                        guild_id VARCHAR(24) PRIMARY KEY, since_ms BIGINT NOT NULL,
                        updated_ms BIGINT NOT NULL, in_voice INT NOT NULL)
                    """);
        }
    }

    static void write(Connection db, String guild, Map<Key, Counts> batch, long now, int voice) throws SQLException {
        boolean sqlite = db.getMetaData().getDatabaseProductName().equalsIgnoreCase("SQLite");
        SqlTransaction.execute(db, () -> {
            String upsert = """
                    INSERT INTO discord_activity_daily(guild_id, activity_day, member_id, messages, voice_ms, attempts, correct)
                    VALUES(?,?,?,?,?,?,?)
                    """ + (sqlite ? """
                    ON CONFLICT(guild_id,activity_day,member_id) DO UPDATE SET
                    messages=messages+excluded.messages, voice_ms=voice_ms+excluded.voice_ms,
                    attempts=attempts+excluded.attempts, correct=correct+excluded.correct
                    """ : """
                    ON DUPLICATE KEY UPDATE messages=messages+VALUES(messages), voice_ms=voice_ms+VALUES(voice_ms),
                    attempts=attempts+VALUES(attempts), correct=correct+VALUES(correct)
                    """);
            try (var stmt = db.prepareStatement(upsert)) {
                for (var entry : batch.entrySet()) {
                    Counts counts = entry.getValue();
                    stmt.setString(1, guild);
                    stmt.setString(2, entry.getKey().day().toString());
                    stmt.setString(3, entry.getKey().member());
                    stmt.setLong(4, counts.messages());
                    stmt.setLong(5, counts.voiceMs());
                    stmt.setLong(6, counts.attempts());
                    stmt.setLong(7, counts.correct());
                    stmt.addBatch();
                }
                if (!batch.isEmpty()) stmt.executeBatch();
            }
            BotStore.update(db, """
                    INSERT INTO discord_activity_status(guild_id,since_ms,updated_ms,in_voice) VALUES(?,?,?,?)
                    """ + (sqlite ? "ON CONFLICT(guild_id) DO UPDATE SET updated_ms=excluded.updated_ms,in_voice=excluded.in_voice"
                    : "ON DUPLICATE KEY UPDATE updated_ms=VALUES(updated_ms),in_voice=VALUES(in_voice)"),
                    guild, now, now, voice);
            BotStore.update(db, "DELETE FROM discord_activity_daily WHERE guild_id=? AND activity_day<?",
                    guild, day(now).minusDays(89).toString());
            return null;
        });
    }
}
