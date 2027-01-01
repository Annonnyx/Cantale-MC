package fr.cantale.plugin.prestige;

import fr.cantale.plugin.quests.*;
import java.sql.*;
import java.util.UUID;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class ProgressionTest {
    private Connection db;
    private final UUID player = UUID.randomUUID();
    private final boolean sqlite = System.getenv("CANTALE_TEST_MYSQL_URL") == null;

    @BeforeEach void open() throws SQLException {
        if (sqlite) db = DriverManager.getConnection("jdbc:sqlite::memory:");
        else {
            var url = System.getenv("CANTALE_TEST_MYSQL_URL");
            assertTrue(url.matches("jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/cantale_test[_a-z0-9]*"));
            db = DriverManager.getConnection(url, System.getenv("CANTALE_TEST_MYSQL_USER"),
                    System.getenv("CANTALE_TEST_MYSQL_PASSWORD"));
        }
        try (var s = db.createStatement()) {
            s.execute("CREATE TEMPORARY TABLE players(uuid VARCHAR(36) PRIMARY KEY,balance REAL,couronnes INTEGER,prestige_crown_tier INTEGER)");
            s.execute("CREATE TEMPORARY TABLE player_prestige(uuid VARCHAR(36) PRIMARY KEY,points INTEGER,pending_points INTEGER DEFAULT 0)");
            s.execute("CREATE TEMPORARY TABLE quest_progress(owner_id VARCHAR(64),instance_id VARCHAR(191),amount INTEGER,accepted INTEGER,completed INTEGER,outcome VARCHAR(12) DEFAULT '',PRIMARY KEY(owner_id,instance_id))");
            s.execute("INSERT INTO players VALUES ('" + player + "',5000,3,0)");
        }
    }

    @AfterEach void close() throws SQLException { if (db != null) db.close(); }

    private GeneratedQuest quest(String day, boolean rare) {
        return new GeneratedQuest("SOLO:DAILY:" + day + ":iron","iron","Fer",QuestObjectiveType.MINE,
                "IRON",5,QuestPeriod.DAILY,QuestScope.SOLO,0,0,rare);
    }

    private void accept(GeneratedQuest q) throws SQLException {
        QuestProgressStore.save(db, sqlite, player.toString(), q.id(), 0, true, false);
    }

    private void rare(String day) throws SQLException {
        var q = quest(day, true);
        accept(q);
        assertTrue(QuestProgressStore.finish(db, player.toString(), q, 5, false));
        assertFalse(QuestProgressStore.finish(db, player.toString(), q, 5, false));
    }

    @Test void abandonedIsTerminalForThatPlayerAndIntervalOnly() throws Exception {
        var q = quest("today", true);
        accept(q);
        assertTrue(QuestProgressStore.finish(db, player.toString(), q, 2, true));
        QuestProgressStore.save(db,sqlite,player.toString(),q.id(),4,true,false);
        assertFalse(QuestProgressStore.finish(db, player.toString(), q, 5, false));
        assertEquals(0, PrestigePromotion.status(db,player).rare());
        var other = UUID.randomUUID().toString();
        QuestProgressStore.save(db,sqlite,other,q.id(),0,true,false);
        assertTrue(QuestProgressStore.finish(db, other, q, 5, false));
        rare("tomorrow");
        assertEquals(1, PrestigePromotion.status(db,player).rare());
    }

    @Test void oldFormatNormalCompletionAndRareRoundTrip() throws Exception {
        var q = quest("today",true);
        assertEquals(q,GeneratedQuest.deserialize(q.serialize()));
        String old = q.serialize().substring(0,q.serialize().lastIndexOf('\t'));
        var normal = GeneratedQuest.deserialize(old);
        assertFalse(normal.rare());
        accept(normal);
        assertFalse(QuestProgressStore.finish(db,player.toString(),normal,2,false));
        assertTrue(QuestProgressStore.finish(db,player.toString(),normal,5,false));
        assertFalse(QuestProgressStore.finish(db,player.toString(),normal,5,true));
        assertEquals(0,PrestigePromotion.status(db,player).rare());
    }

    @Test void paysOnceAndKeepsExcessPointsForNextLevel() throws Exception {
        PrestigePromotion.earn(db,sqlite,player,2000);
        assertEquals(0, PrestigePromotion.status(db,player).tier());
        assertFalse(PrestigePromotion.purchase(db,player,1,1));
        rare("today");
        assertFalse(PrestigePromotion.purchase(db,player,1,0));
        assertFalse(PrestigePromotion.purchase(db,player,2,2));
        assertTrue(PrestigePromotion.purchase(db,player,1,1));
        assertFalse(PrestigePromotion.purchase(db,player,1,1));
        var state=PrestigePromotion.status(db,player);
        assertEquals(2000,state.total());
        assertEquals(1,state.tier());
        assertEquals(0,state.balance());
        try (var s=db.createStatement();var row=s.executeQuery("SELECT couronnes FROM players")) {
            assertTrue(row.next());
            assertEquals(13,row.getInt(1));
        }
        rare("next");
        rare("last");
        assertFalse(PrestigePromotion.purchase(db,player,2,2));
    }

    @Test void migrationHonorsExistingTierAndNoAutomaticUnlock() throws Exception {
        try(var s=db.createStatement()) {
            s.execute("INSERT INTO player_prestige (uuid,points) VALUES ('"+player+"',3490)");
        }
        PrestigePromotion.earn(db,sqlite,player,40);
        var state=PrestigePromotion.status(db,player);
        assertEquals(2,state.tier());
        assertEquals(3530,state.total());
        assertFalse(PrestigeRules.feedUnlocked(3499));
        assertFalse(state.ready(20));
    }

    @Test void sqlFailureAfterDebitRollsBackPurchase() throws Exception {
        if (!sqlite) return;
        PrestigePromotion.earn(db,true,player,500);
        rare("today");
        try (var s=db.createStatement()) {
            s.execute("CREATE TEMP TRIGGER refuse BEFORE UPDATE ON player_prestige BEGIN SELECT RAISE(ABORT,'test'); END");
        }
        assertThrows(SQLException.class,()->PrestigePromotion.purchase(db,player,1,1));
        assertEquals(5000,PrestigePromotion.status(db,player).balance());
        assertEquals(0,PrestigePromotion.status(db,player).tier());
    }
}
