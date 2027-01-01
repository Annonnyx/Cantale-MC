package fr.cantale.plugin.prestige;

import java.sql.*;
import java.util.UUID;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class KingdomPromotionTest {
    private Connection db;
    private final UUID leader = UUID.randomUUID();

    @BeforeEach void setup() throws SQLException {
        var url = System.getenv("CANTALE_TEST_MYSQL_URL");
        if (url == null) db = DriverManager.getConnection("jdbc:sqlite::memory:");
        else {
            assertTrue(url.matches("jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/cantale_test[_a-z0-9]*"));
            db = DriverManager.getConnection(url, System.getenv("CANTALE_TEST_MYSQL_USER"),
                    System.getenv("CANTALE_TEST_MYSQL_PASSWORD"));
        }
        try (var stmt = db.createStatement()) {
            stmt.execute("CREATE TEMPORARY TABLE factions(id INTEGER PRIMARY KEY, leader_uuid VARCHAR(36),balance REAL,prestige INTEGER,prestige_pending INTEGER DEFAULT 0)");
            stmt.execute("CREATE TEMPORARY TABLE claims(faction_id INTEGER)");
            stmt.execute("CREATE TEMPORARY TABLE quest_winners(faction_id INTEGER, instance_id VARCHAR(191))");
            stmt.execute("CREATE TEMPORARY TABLE faction_bank_log(faction_id INTEGER, player_uuid VARCHAR(36),player_name VARCHAR(32),action VARCHAR(32),amount REAL,balance_after REAL,reason VARCHAR(200),created_at BIGINT)");
            stmt.execute("INSERT INTO factions VALUES (1,'" + leader + "',100000,0,0)");
            stmt.execute("INSERT INTO claims VALUES (1),(1),(1),(1),(2)");
        }
    }

    @AfterEach void close() throws SQLException { if (db != null) db.close(); }

    @Test void noAutomaticPromotionAndOnlyLeaderCanPayOnce() throws Exception {
        assertNull(KingdomPromotion.purchase(db,1,leader,"Chef",1));
        assertEquals(199, KingdomPromotion.earn(db,1,700));
        var state = KingdomPromotion.read(db,1);
        assertEquals(0, state.tier());
        assertEquals(700, state.total());
        assertEquals(4, state.claims());
        assertNull(KingdomPromotion.purchase(db,1,UUID.randomUUID(),"Membre",1));
        assertEquals(100000, KingdomPromotion.read(db,1).bank());
        state = KingdomPromotion.purchase(db,1,leader,"Chef",1);
        assertEquals(1, state.tier());
        assertEquals(599, state.points());
        assertEquals(75000, state.bank());
        assertNull(KingdomPromotion.purchase(db,1,leader,"Chef",1));
        assertNull(KingdomPromotion.purchase(db,1,leader,"Chef",2));
        try (var s = db.createStatement()) {
            s.execute("INSERT INTO quest_winners VALUES(1,'FACTION:DAILY:day:x'),(2,'FACTION:WEEKLY:week:x')");
            assertFalse(KingdomPromotion.read(db,1).ready());
            s.execute("INSERT INTO quest_winners VALUES(1,'FACTION:WEEKLY:week:b')");
            state = KingdomPromotion.purchase(db,1,leader,"Chef",2);
            assertEquals(2, state.tier());
            assertEquals(700, state.points());
            assertEquals(0, state.bank());
            try (var rows = s.executeQuery("SELECT COUNT(*),SUM(amount) FROM faction_bank_log")) {
                assertTrue(rows.next());
                assertEquals(2, rows.getInt(1));
                assertEquals(100000, rows.getInt(2));
            }
        }
    }

    @Test void insufficientBankAndMissingClaimsPreventPayment() throws Exception {
        KingdomPromotion.earn(db,1,200);
        try (var s = db.createStatement()) {
            s.execute("UPDATE factions SET balance=24999");
            assertNull(KingdomPromotion.purchase(db,1,leader,"Chef",1));
            s.execute("UPDATE factions SET balance=25000");
            s.execute("UPDATE claims SET faction_id=2");
            assertNull(KingdomPromotion.purchase(db,1,leader,"Chef",1));
            var state = KingdomPromotion.read(db,1);
            assertEquals(0, state.tier());
            assertEquals(200, state.total());
            assertEquals(25000, state.bank());
        }
    }

    @Test void oldRanksPersistAndMaximumHasNoPurchase() throws Exception {
        try (var stmt = db.createStatement()) {
            stmt.execute("UPDATE factions SET prestige=5100");
        }
        assertEquals(5150, KingdomPromotion.earn(db,1,50));
        assertNull(KingdomPromotion.read(db,1).next());
        assertNull(KingdomPromotion.purchase(db,1,leader,"Chef",6));
        assertEquals(100000, KingdomPromotion.read(db,1).bank());
    }

    @Test void logFailureRestoresBankAndRank() throws Exception {
        KingdomPromotion.earn(db,1,200);
        try (var stmt = db.createStatement()) {
            stmt.execute("ALTER TABLE faction_bank_log ADD COLUMN mandatory INTEGER NOT NULL");
        }
        assertThrows(SQLException.class, () -> KingdomPromotion.purchase(db,1,leader,"Chef",1));
        var state = KingdomPromotion.read(db,1);
        assertTrue(db.getAutoCommit());
        assertEquals(0, state.tier());
        assertEquals(200, state.total());
        assertEquals(100000, state.bank());
    }
}
