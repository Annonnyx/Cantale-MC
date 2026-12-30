package fr.cantale.plugin.web;

import org.junit.jupiter.api.Test;

import java.sql.DriverManager;

import static org.junit.jupiter.api.Assertions.*;

class AdminActionClaimTest {
    @Test
    void actionRequiresAnExistingPendingRowAndRunsOnce() throws Exception {
        try (var conn = DriverManager.getConnection("jdbc:sqlite::memory:"); var s = conn.createStatement()) {
            s.execute("""
                    CREATE TABLE web_admin_actions (id INTEGER PRIMARY KEY, type TEXT, target_uuid TEXT,
                        target_name TEXT, payload TEXT, actor_discord_id TEXT, status TEXT)
                    """);
            s.execute("INSERT INTO web_admin_actions VALUES (5,'msg',NULL,'Joueur','Bonjour','7','pending')");
            assertNull(AdminActionClaim.reserve(conn, 0));
            assertNull(AdminActionClaim.reserve(conn, 42));
            var action = AdminActionClaim.reserve(conn, 5);
            assertEquals("msg", action.type());
            assertEquals("Bonjour", action.payload());
            assertEquals("Joueur", action.targetName());
            assertNull(AdminActionClaim.reserve(conn, 5));
            assertTrue(conn.getAutoCommit());
        }
    }
}
