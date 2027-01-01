package fr.cantale.plugin.discord;

import fr.cantale.plugin.discord.host.DiscordHost;
import java.sql.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Accès borné à la base partagée, sans attente SQL sur Paper ni sur la passerelle JDA. */
public final class BotStore implements AutoCloseable {
    private final DiscordHost plugin;
    private final ThreadPoolExecutor workers = new ThreadPoolExecutor(2, 2, 30, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(256), Thread.ofPlatform().daemon().name("cantale-discord-", 0).factory());
    public BotStore(DiscordHost plugin) { this.plugin = plugin; }

    @FunctionalInterface public interface Query<T> { T run(Connection connection) throws SQLException; }

    public <T> void submit(String label, Query<T> query, Consumer<T> success, Runnable fail) {
        try {
            workers.execute(() -> {
                T value;
                try (Connection db = plugin.getDatabaseManager().getConnection()) {
                    if (db == null) throw new SQLException();
                    value = query.run(db);
                } catch (Exception error) {
                    plugin.getLogger().warning("[Discord] " + label + " indisponible · " + error.getClass().getSimpleName());
                    fail.run();
                    return;
                }
                try { success.accept(value); }
                catch (RuntimeException error) {
                    plugin.getLogger().warning("[Discord] Suite de " + label + " refusée · " + error.getClass().getSimpleName());
                    fail.run();
                }
            });
        } catch (RejectedExecutionException full) {
            plugin.getLogger().warning("[Discord] File pleine ou fermée pour " + label);
            fail.run();
        }
    }

    public void write(String label, Query<?> query) { submit(label, query, ignored -> {}, () -> {}); }

    public static void initialize(Connection c) throws SQLException {
        ActivityStore.initialize(c);
        SupportHistory.initialize(c);
        fr.cantale.plugin.database.EventBets.initialize(c);
        GiveawayStore.initialize(c);
        DiscordOutbox.initialize(c);
        RoleCleanup.initialize(c);
        try (var s = c.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS bot_state(
                    state_key VARCHAR(180) PRIMARY KEY, payload TEXT NOT NULL, lease_until BIGINT NOT NULL,
                    holder VARCHAR(40) NOT NULL, changed_ms BIGINT NOT NULL)
                """);
        }
    }

    public static int update(Connection db, String sql, Object... args) throws SQLException {
        try (var stmt = db.prepareStatement(sql)) {
            for (int i=0; i<args.length; i++) stmt.setObject(i+1, args[i]);
            return stmt.executeUpdate();
        }
    }

    public static boolean duplicate(SQLException e) {
        return e.getErrorCode() == 1062 || (e.getErrorCode() == 19 && e.getMessage().contains("UNIQUE"));
    }

    public static String read(Connection db, String key) throws SQLException {
        try (var stmt = db.prepareStatement("SELECT payload FROM bot_state WHERE state_key=?")) {
            stmt.setString(1,key);
            try (var rs = stmt.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    /** Le jeton protège la nouvelle réservation des confirmations tardives. */
    public static boolean reserve(Connection db, String key, String token, long now, long duration) throws SQLException {
        if (update(db, "UPDATE bot_state SET lease_until=?,holder=?,changed_ms=? WHERE state_key=? AND lease_until<=?",
                now+duration, token, now, key, now) == 1) return true;
        try {
            return update(db, "INSERT INTO bot_state(state_key,payload,lease_until,holder,changed_ms) VALUES(?,?,?,?,?)",
                    key, "", now+duration, token, now) == 1;
        } catch (SQLException e) {
            if (duplicate(e)) return false;
            throw e;
        }
    }

    public static boolean finish(Connection db, String key, String token, String payload, long until) throws SQLException {
        return update(db, "UPDATE bot_state SET payload=?,lease_until=?,holder='',changed_ms=? WHERE state_key=? AND holder=?",
                payload, until, System.currentTimeMillis(), key, token) == 1;
    }

    @Override public void close() { workers.shutdown(); }
}
