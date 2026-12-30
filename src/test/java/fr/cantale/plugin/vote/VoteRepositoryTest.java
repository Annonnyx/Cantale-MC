package fr.cantale.plugin.vote;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.*;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VoteRepositoryTest {
    private final UUID player = UUID.randomUUID();
    private final long now = Instant.parse("2026-12-30T12:00:00Z").getEpochSecond();
    private Connection db;

    @BeforeEach
    void open() throws SQLException {
        db = DriverManager.getConnection("jdbc:sqlite::memory:");
        try (Statement s = db.createStatement()) {
            s.execute("CREATE TABLE vote_party (id INTEGER PRIMARY KEY, day INTEGER, count INTEGER, goal INTEGER)");
            s.execute("INSERT INTO vote_party VALUES (1,0,0,2)");
            s.execute("CREATE TABLE vote_external_ids (site TEXT, external_id TEXT, player_name TEXT, claimed_at INTEGER, PRIMARY KEY(site,external_id))");
            s.execute("""
                    CREATE TABLE vote_stats (player_uuid TEXT PRIMARY KEY, player_name TEXT, total_votes INTEGER DEFAULT 0,
                        last_vote_day INTEGER DEFAULT 0, last_vote_at INTEGER, streak_days INTEGER DEFAULT 0,
                        monthly_votes INTEGER DEFAULT 0, last_month INTEGER DEFAULT 0)
                    """);
            s.execute("""
                    CREATE TABLE votes (id INTEGER PRIMARY KEY, player_uuid TEXT, player_name TEXT, site TEXT,
                        address TEXT, tier TEXT, reward_summary TEXT, delivered INTEGER, delivered_at INTEGER, voted_at INTEGER)
                    """);
        }
    }

    @AfterEach
    void close() throws SQLException {
        db.close();
    }

    private VoteRepository.Receipt vote(long date, String id) throws SQLException {
        return VoteRepository.record(db, true, new VoteRepository.Request(player, "Recette", "site", "Site",
                "", id, "1× Cadeau du Roi", 1, 2, date));
    }

    private int value(String query) throws SQLException {
        try (Statement s = db.createStatement(); ResultSet result = s.executeQuery(query)) {
            assertTrue(result.next());
            return result.getInt(1);
        }
    }

    @Test
    void cooldownAndExternalIdDoNotCountTwice() throws SQLException {
        assertFalse(vote(now, null).party());
        assertNull(vote(now + 1, "api1"));
        assertNull(vote(now + 3600, "api1"));
        assertTrue(vote(now + 3600, "api2").party());
        assertFalse(vote(now + 7200, "api3").party());
        assertEquals(3, value("SELECT count FROM vote_party"));
        assertEquals(3, value("SELECT monthly_votes FROM vote_stats"));
        assertEquals(3, value("SELECT COUNT(*) FROM votes WHERE delivered=0"));
    }

    @Test
    void rolloverPreservesLifetimeAndResetsOnlyTheRightCounters() throws SQLException {
        vote(now, null);
        assertEquals(2, vote(now + 86400, null).streak());
        assertEquals(2, value("SELECT monthly_votes FROM vote_stats"));
        assertEquals(1, value("SELECT count FROM vote_party"));
        var january = vote(now + 2 * 86400, null);
        assertEquals(3, january.total());
        assertEquals(3, january.streak());
        assertEquals(1, value("SELECT monthly_votes FROM vote_stats"));
        assertEquals(1, vote(now + 4 * 86400, null).streak());
    }

    @Test
    void storageFailureRollsBackIncludingExternalId() throws SQLException {
        try (Statement s = db.createStatement()) {
            s.execute("CREATE TRIGGER unavailable BEFORE UPDATE ON vote_party BEGIN SELECT RAISE(ABORT,'offline'); END");
        }
        assertThrows(SQLException.class, () -> vote(now, "retry"));
        assertTrue(db.getAutoCommit());
        for (String table : new String[]{"votes", "vote_stats", "vote_external_ids"}) {
            assertEquals(0, value("SELECT COUNT(*) FROM " + table));
        }
    }

    @Test
    void automaticAndManualClaimCannotDeliverTwice() throws SQLException {
        long id = vote(now, null).id();
        assertFalse(VoteRepository.claim(db, id, UUID.randomUUID()));
        assertTrue(VoteRepository.claim(db, id, player));
        assertFalse(VoteRepository.claim(db, id, player));
    }

    @Test
    void firstVoteCanRecreateMissingCounter() throws SQLException {
        try (Statement s = db.createStatement()) {
            s.execute("UPDATE vote_party SET id=2");
        }
        assertFalse(vote(now, null).party());
        assertEquals(1, value("SELECT count FROM vote_party WHERE id=1"));
    }

    @Test
    void monthlyPrizeIsDurableAcrossRestartAndPaidOnce() throws SQLException {
        try (Statement s = db.createStatement()) {
            s.execute("""
                    CREATE TABLE vote_monthly_rewards (month_id INTEGER, position_id INTEGER,
                      player_uuid TEXT, delivered INTEGER DEFAULT 0, PRIMARY KEY(month_id,position_id))
                    """);
        }
        vote(now, null);
        vote(now + 2 * 86400, null);
        var december = java.time.YearMonth.of(2026, 12);
        VoteRepository.settleMonth(db, true, december, 3);
        var prizes = VoteRepository.pendingPrizes(db, player);
        assertEquals(java.util.List.of(new VoteRepository.Prize(202612, 1)), prizes);
        assertFalse(VoteRepository.claimPrize(db, UUID.randomUUID(), prizes.getFirst()));
        assertTrue(VoteRepository.claimPrize(db, player, prizes.getFirst()));
        VoteRepository.settleMonth(db, true, december, 3);
        assertTrue(VoteRepository.pendingPrizes(db, player).isEmpty());
        assertFalse(VoteRepository.claimPrize(db, player, prizes.getFirst()));
    }

    @Test
    void legacyRewardsUsePluginCratesAndKeepCustomCommands() {
        assertEquals("crate give %player% vote 2", VoteRewardManager.normalizeCommand("give %player% cantale:crate_vote 2"));
        assertEquals("give %player% diamond 1", VoteRewardManager.normalizeCommand("give %player% diamond 1"));
    }
}
