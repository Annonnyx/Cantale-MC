package fr.cantale.plugin.discord;

import java.sql.Connection;
import java.sql.SQLException;

/** Dernier classement public de royaume. Une écriture asynchrone tardive ne peut pas écraser la finale. */
public final class ChallengeBoard {
    private ChallengeBoard() {}

    public static boolean publish(Connection db, long guild, String text, long updated, long expires) throws SQLException {
        String key = "challenge:" + guild;
        try {
            return BotStore.update(db, "INSERT INTO bot_state(state_key,payload,holder,lease_until,changed_ms) VALUES(?,?,'',?,?)",
                    key, text, expires, updated) == 1;
        } catch (SQLException e) {
            if (!BotStore.duplicate(e)) throw e;
            return BotStore.update(db, "UPDATE bot_state SET payload=?,lease_until=?,changed_ms=? WHERE state_key=? AND changed_ms<?",
                    text, expires, updated, key, updated) == 1;
        }
    }

    public static String read(Connection db, long guild, long now) throws SQLException {
        try (var stmt = db.prepareStatement("SELECT payload,changed_ms FROM bot_state WHERE state_key=? AND lease_until>?")) {
            stmt.setString(1, "challenge:" + guild);
            stmt.setLong(2, now);
            try (var rows = stmt.executeQuery()) {
                return rows.next() ? rows.getString(1) + "\nActualisé <t:" + rows.getLong(2) / 1000 + ":R>."
                        : "Aucun défi de royaume récent. Consulte aussi `/events` en jeu.";
            }
        }
    }
}
