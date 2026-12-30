package fr.cantale.plugin.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import fr.cantale.plugin.discord.*;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.function.IntFunction;

import static fr.cantale.plugin.database.DiscordLinkRepository.*;
import static fr.cantale.plugin.database.DiscordPaymentRepository.Status.*;
import static org.junit.jupiter.api.Assertions.*;

/** Par défaut SQLite en mémoire. L'option MySQL exige une base locale de recette vide. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BotTransactionTest {
    private static final Clock CLOCK = Clock.fixed(Instant.ofEpochSecond(1_800_000_000L), ZoneOffset.UTC);
    private final String url = System.getenv("CANTALE_TEST_MYSQL_URL");
    private final boolean sqlite = url == null;
    private HikariDataSource pool;

    @BeforeAll
    void init() throws Exception {
        var config = new HikariConfig();
        DatabasePoolSettings.apply(config, 10, sqlite);
        if (!sqlite) {
            assertTrue(url.matches("jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/cantale_test[_a-z0-9]*"));
            config.setUsername(System.getenv("CANTALE_TEST_MYSQL_USER"));
            config.setPassword(System.getenv("CANTALE_TEST_MYSQL_PASSWORD"));
        }
        config.setJdbcUrl(sqlite ? "jdbc:sqlite::memory:" : url);
        pool = new HikariDataSource(config);
        try (var conn = pool.getConnection(); var s = conn.createStatement()) {
            s.execute("CREATE TABLE players(uuid VARCHAR(36) PRIMARY KEY, username VARCHAR(32), balance REAL CHECK(balance<=5000), balance_peak REAL DEFAULT 0)");
            s.execute("CREATE TABLE player_permissions(uuid VARCHAR(36) PRIMARY KEY, role VARCHAR(32), updated_at INTEGER, last_cantox_claim VARCHAR(10), last_monthly_lives VARCHAR(10))");
            s.execute("CREATE TABLE discord_links(discord_id VARCHAR(32) PRIMARY KEY, uuid VARCHAR(36), linked_at INTEGER, discord_username VARCHAR(64) NOT NULL, discord_display_name VARCHAR(64))");
            s.execute("CREATE TABLE link_codes(code VARCHAR(10) PRIMARY KEY,uuid VARCHAR(36),player_name VARCHAR(32),used INTEGER DEFAULT 0,expires_at INTEGER)");
            DiscordPaymentRepository.initialize(conn);
            DiscordDelivery.initialize(conn);
            BotStore.initialize(conn);
            BotStore.initialize(conn);
            s.execute("CREATE TABLE pending_rewards(id INTEGER PRIMARY KEY " + (sqlite ? "AUTOINCREMENT" : "AUTO_INCREMENT")
                    + ",player_uuid VARCHAR(36),reward_type VARCHAR(32),reward_value TEXT,quantity INTEGER,claimed INTEGER,created_at INTEGER)");
        }
    }

    @AfterAll void close() { if (pool != null) pool.close(); }

    private UUID player(String name, int balance) throws Exception {
        UUID id = UUID.randomUUID();
        try (var conn = pool.getConnection(); var ps = conn.prepareStatement(
                "INSERT INTO players(uuid,username,balance) VALUES(?,?,?)")) {
            ps.setString(1, id.toString());
            ps.setString(2, name);
            ps.setInt(3, balance);
            ps.executeUpdate();
        }
        return id;
    }

    private double balance(UUID id) throws Exception {
        try (var conn = pool.getConnection(); var ps = conn.prepareStatement("SELECT balance FROM players WHERE uuid=?")) {
            ps.setString(1, id.toString());
            try (var rs = ps.executeQuery()) { assertTrue(rs.next()); return rs.getDouble(1); }
        }
    }

    private void code(UUID uuid, String code, String name, int validity) throws Exception {
        try (var conn = pool.getConnection(); var ps = conn.prepareStatement(
                "INSERT INTO link_codes(code,uuid,player_name,expires_at) VALUES(?,?,?,?)")) {
            ps.setString(1, code);
            ps.setString(2, uuid.toString());
            ps.setString(3, name);
            ps.setLong(4, CLOCK.instant().getEpochSecond() + validity);
            ps.executeUpdate();
        }
    }

    private void bind(UUID id, String discord) throws Exception {
        try (var conn = pool.getConnection()) {
            replace(conn, sqlite, id.toString(), new Account(discord, discord, discord), CLOCK);
        }
    }

    private <T> List<T> race(IntFunction<Callable<T>> task) throws Exception {
        var start = new CyclicBarrier(2);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var a = workers.submit(() -> { start.await(5, TimeUnit.SECONDS); return task.apply(0).call(); });
            var b = workers.submit(() -> { start.await(5, TimeUnit.SECONDS); return task.apply(1).call(); });
            return List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void duplicateInteractionAndOverdraft() throws Exception {
        var sender = player("payer", 100);
        var target = player("Recipient", 0);
        bind(sender, "dc-pay");
        var same = race(i -> () -> {
            try (var c = pool.getConnection()) {
                return DiscordPaymentRepository.pay(c, "payment", "dc-pay", "recipient", 30, sqlite).status();
            }
        });
        assertTrue(same.containsAll(List.of(PAID, REPLAY)), same.toString());
        var other = race(i -> () -> {
            try (var c = pool.getConnection()) {
                return DiscordPaymentRepository.pay(c, "next" + i, "dc-pay", "Recipient", 60, sqlite).status();
            }
        });
        assertTrue(other.containsAll(List.of(PAID, INSUFFICIENT)), other.toString());
        assertEquals(10, balance(sender));
        assertEquals(90, balance(target));
    }

    @Test
    void failedCreditRollsBackDebitAndReceipt() throws Exception {
        var sender = player("Buyer", 200);
        var target = player("Full", 4999);
        bind(sender, "dc-failure");
        try (var conn = pool.getConnection()) {
            assertThrows(SQLException.class, () -> DiscordPaymentRepository.pay(conn, "fail", "dc-failure", "Full", 3, sqlite));
            assertTrue(conn.getAutoCommit());
            assertFalse(DiscordPaymentRepository.committed(conn, "fail"));
            assertEquals(INVALID, DiscordPaymentRepository.pay(conn, "x", "dc-failure", "Full", Double.NaN, sqlite).status());
            assertEquals(SELF, DiscordPaymentRepository.pay(conn, "y", "dc-failure", "Buyer", 2, sqlite).status());
        }
        assertEquals(200, balance(sender));
        assertEquals(4999, balance(target));
    }

    @Test
    void doubleRedemptionOfBedrockCode() throws Exception {
        var uuid = player(".Lou", 0);
        code(uuid, "ABCDE1", ".Lou", 20);
        var results = race(i -> () -> {
            try (var conn = pool.getConnection()) {
                return redeem(conn, sqlite, new Account("dc-bed" + i, "Lou", null), "ABCDE1", "lou", ".", CLOCK).status();
            }
        });
        assertTrue(results.containsAll(List.of(Status.LINKED, Status.INVALID)), results.toString());
    }

    @Test
    void twoValidCodesForSamePlayer() throws Exception {
        var uuid = player("Jules", 0);
        code(uuid, "MC1", "Jules", 10);
        code(uuid, "MC2", "Jules", 10);
        var results = race(i -> () -> {
            try (var conn = pool.getConnection()) {
                return redeem(conn, sqlite, new Account("dc-" + i, "Jules", null), "MC" + (i + 1), "Jules", ".", CLOCK).status();
            }
        });
        assertTrue(results.containsAll(List.of(Status.LINKED, Status.CONFLICT)), results.toString());
    }

    @Test
    void failedLinkKeepsCodeAndForcedReplacementKeepsOldLink() throws Exception {
        var uuid = player("Alex", 0);
        code(uuid, "VALID", "Alex", 10);
        code(uuid, "OLD", "Alex", 0);
        var account = new Account("dc-alex", "Alex", null);
        var broken = new Account("invalid", null, null);
        try (var conn = pool.getConnection()) {
            assertEquals(Status.INVALID, redeem(conn, sqlite, account, "OLD", "Alex", ".", CLOCK).status());
            assertEquals(Status.INVALID, redeem(conn, sqlite, account, "VALID", "Autre", ".", CLOCK).status());
            assertThrows(SQLException.class, () -> redeem(conn, sqlite, broken, "VALID", "Alex", ".", CLOCK));
            assertEquals(Status.LINKED, redeem(conn, sqlite, account, "VALID", "Alex", ".", CLOCK).status());
            assertThrows(SQLException.class, () -> replace(conn, sqlite, uuid.toString(), broken, CLOCK));
            assertEquals(List.of(new Previous(uuid.toString(), "dc-alex")), replace(conn, sqlite, uuid.toString(), account, CLOCK));
        }
        var other = player("Max", 0);
        code(other, "MAX", "Max", 10);
        try (var conn = pool.getConnection()) {
            assertEquals(Status.CONFLICT, redeem(conn, sqlite, account, "MAX", "Max", ".", CLOCK).status());
        }
    }

    @Test
    void roleAndMonthlyChangesPreserveDaily() throws Exception {
        var uuid = player("RankChange", 0);
        try (var conn = pool.getConnection()) {
            assertEquals(DailyClaimRepository.Result.GRANTED, DailyClaimRepository.grant(conn, sqlite, uuid, 1000, CLOCK));
            PlayerPermissionRepository.setRole(conn, sqlite, uuid, "VIP");
            PlayerPermissionRepository.setMonth(conn, sqlite, uuid, "2026-12-01");
            assertEquals(DailyClaimRepository.Result.ALREADY_CLAIMED,
                    DailyClaimRepository.grant(conn, sqlite, uuid, 1000, CLOCK));
            try (var st = conn.prepareStatement("SELECT role, last_monthly_lives FROM player_permissions WHERE uuid=?")) {
                st.setString(1, uuid.toString());
                try (var rs = st.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals("VIP", rs.getString(1));
                    assertEquals("2026-12-01", rs.getString(2));
                }
            }
            PlayerPermissionRepository.setRole(conn, sqlite, uuid, "NONE");
            assertEquals(DailyClaimRepository.Result.ALREADY_CLAIMED,
                    DailyClaimRepository.grant(conn, sqlite, uuid, 1000, CLOCK));
        }
        assertEquals(1000, balance(uuid));
    }

    @Test
    void oneDailyEvenWithTwoCallers() throws Exception {
        var uuid = player("Daily", 100);
        var results = race(i -> () -> {
            try (var conn = pool.getConnection()) {
                return DailyClaimRepository.grant(conn, sqlite, uuid, 1000, CLOCK);
            }
        });
        assertTrue(results.containsAll(List.of(DailyClaimRepository.Result.GRANTED, DailyClaimRepository.Result.ALREADY_CLAIMED)));
        assertEquals(1100, balance(uuid));
        var limited = player("DailyLimit", 4500);
        try (var conn = pool.getConnection()) {
            assertThrows(SQLException.class, () -> DailyClaimRepository.grant(conn, sqlite, limited, 1000, CLOCK));
            assertEquals(DailyClaimRepository.Result.GRANTED, DailyClaimRepository.grant(conn, sqlite, limited, 100, CLOCK));
        }
    }

    @Test
    void sharedRelayHasOneOwner() throws Exception {
        var results = race(i -> () -> {
            try (var conn = pool.getConnection()) {
                DiscordDelivery.saveRaid(conn, sqlite, 5, 100 + i);
                return DiscordDelivery.claim(conn, 123, 0);
            }
        });
        assertTrue(results.containsAll(List.of(true, false)));
        try (var conn = pool.getConnection()) { assertEquals(101, DiscordDelivery.raidUntil(conn, 5)); }
    }

    @Test void ownerLeaseAndLateCallback() throws Exception {
        var winners = race(i -> () -> {
            try (var db=pool.getConnection()) { return BotStore.reserve(db,"panel/42","node"+i,1,100); }
        });
        assertTrue(winners.containsAll(List.of(true,false)));
        try (var db=pool.getConnection()) {
            assertTrue(BotStore.reserve(db,"panel/42","new",101,100));
            assertFalse(BotStore.finish(db,"panel/42","node0","1",0));
            assertTrue(BotStore.finish(db,"panel/42","new","77",0));
            assertEquals("77",BotStore.read(db,"panel/42"));
        }
    }

    @Test void moderationAndTicketHistoryAreSeparated() throws Exception {
        try (var db=pool.getConnection()) {
            var auto = new SupportHistory.Entry("auto/10","g","123","AUTO","bot","Filtrage","lien","En attente",1000);
            assertTrue(auto.append(db));
            assertFalse(auto.append(db));
            SupportHistory.result(db,"auto/10","Avertissement","Confirmé");
            assertTrue(new SupportHistory.Entry("10","g","123","TICKET","staff","Résolu","partenariat","Confirmé",2000).append(db));
        }
        try (var db=pool.getConnection()) {
            assertEquals(1,SupportHistory.autoCount(db,"g","123",3000));
            assertEquals(0,SupportHistory.autoCount(db,"g","123",86401000));
            assertEquals(0,SupportHistory.autoCount(db,"other","123",3000));
            assertTrue(SupportHistory.recent(db,"g","123",true).contains("Résolu"));
            assertFalse(SupportHistory.recent(db,"g","123",false).contains("partenariat"));
            assertTrue(SupportHistory.recent(db,"g","123",false).contains("Avertissement"));
        }
    }

    @Test void sharedCounterSurvivesReconnection() throws Exception {
        try (var db=pool.getConnection()) {
            assertEquals("ok",CountingStore.advance(db,1,9001,20,11L,10,19).outcome());
            assertNull(CountingStore.advance(db,1,9001,20,11L,0,0));
        }
        try (var db=pool.getConnection()) {
            assertEquals("author",CountingStore.advance(db,1,9002,20,12L,0,0).outcome());
            assertEquals("number",CountingStore.advance(db,1,9003,21,13L,0,0).outcome());
            assertEquals("ok",CountingStore.advance(db,1,9004,21,12L,0,0).outcome());
        }
    }

    @Test void outboxExpiryAndConcurrentDelivery() throws Exception {
        try (var db=pool.getConnection()) {
            assertTrue(DiscordOutbox.enqueue(db,7,9,"war",1,"Siège","début",100));
            assertFalse(DiscordOutbox.enqueue(db,7,9,"war",1,"Siège","début",101));
            assertTrue(DiscordOutbox.enqueue(db,8,9,"wanted",1,"Prime","fin",100));
            assertTrue(DiscordOutbox.reserve(db,8,300100).isEmpty());
        }
        var counts=race(i -> () -> {
            try (var db=pool.getConnection()) { return DiscordOutbox.reserve(db,7,101).size(); }
        });
        assertTrue(counts.containsAll(List.of(0,1)));
        try (var db=pool.getConnection()) {
            assertTrue(DiscordOutbox.reserve(db,7,60101).getFirst().uncertain());
            assertTrue(DiscordOutbox.reserve(db,7,43200100).isEmpty());
        }
    }

    @Test void oneDrawAndOneDeliveryDespiteTwoNodes() throws Exception {
        var uuid=player("Prize",0);
        bind(uuid,"winner");
        try (var db=pool.getConnection()) {
            assertTrue(GiveawayStore.open(db,"g","ch","raffle",500,1,
                    List.of(new GiveawayStore.Reward("CANTOX","80",1),new GiveawayStore.Reward("ITEM","CANTALAME",1))));
            assertEquals(1,GiveawayStore.join(db,"raffle","winner",300));
            assertEquals(0,GiveawayStore.join(db,"raffle","winner",400));
            assertEquals(-1,GiveawayStore.join(db,"raffle","late",500));
            assertNull(GiveawayStore.close(db,"raffle",499));
        }
        var frozen=race(i -> () -> {
            try (var db=pool.getConnection()) { return GiveawayStore.close(db,"raffle",500)!=null; }
        });
        assertTrue(frozen.containsAll(List.of(true,false)));
        try (var db=pool.getConnection()) {
            assertEquals(List.of("winner"),GiveawayStore.close(db,"raffle",120500).winners());
        }
        var sent=race(i -> () -> {
            try (var db=pool.getConnection()) { return GiveawayStore.deliver(db,"g",121000); }
        });
        assertEquals(2,sent.getFirst()+sent.getLast());
        long cash, item;
        try (var db=pool.getConnection();var st=db.createStatement()) {
            assertEquals(0,GiveawayStore.deliver(db,"g",122000));
            try (var rs=st.executeQuery("SELECT id FROM pending_rewards WHERE reward_type='CANTOX'")) {
                assertTrue(rs.next()); cash=rs.getLong(1);
            }
            try (var rs=st.executeQuery("SELECT id FROM pending_rewards WHERE reward_type='ITEM'")) {
                assertTrue(rs.next()); item=rs.getLong(1);
            }
            assertNotNull(PendingRewards.take(db,sqlite,uuid,item));
            assertNull(PendingRewards.take(db,sqlite,uuid,item));
            assertTrue(PendingRewards.finish(db,item,false));
            assertNotNull(PendingRewards.take(db,sqlite,uuid,item));
            assertTrue(PendingRewards.finish(db,item,true));
            assertNull(PendingRewards.take(db,sqlite,uuid,item));
        }
        var claims=race(i -> () -> {
            try (var db=pool.getConnection()) { return PendingRewards.take(db,sqlite,uuid,cash)!=null; }
        });
        assertTrue(claims.containsAll(List.of(true,false)));
        assertEquals(80,balance(uuid));
    }

    @Test void lateLinkAfterPublicationDeliversOnlyOnce() throws Exception {
        var uuid = player("LateWinner", 0);
        try (var db = pool.getConnection()) {
            assertTrue(GiveawayStore.open(db, "lateGuild", "ch", "lateDraw", 500, 1,
                    List.of(new GiveawayStore.Reward("OTHER", "Cosmétique", 1))));
            assertEquals(1, GiveawayStore.join(db, "lateDraw", "delayed", 400));
            assertEquals(List.of("delayed"), GiveawayStore.close(db, "lateDraw", 500).winners());
            try (var st = db.createStatement()) {
                assertEquals(1, st.executeUpdate("UPDATE bot_draw SET published=1 WHERE message_id='lateDraw'"));
            }
            assertEquals(0, GiveawayStore.deliver(db, "lateGuild", 600));
        }
        bind(uuid, "delayed");
        try (var db = pool.getConnection()) {
            assertTrue(GiveawayStore.due(db, "lateGuild", 150000).isEmpty());
            assertEquals(1, GiveawayStore.deliver(db, "lateGuild", 150000));
            assertEquals(0, GiveawayStore.deliver(db, "lateGuild", 151000));
            try (var st = db.prepareStatement("SELECT reward_value FROM pending_rewards WHERE player_uuid=? AND claimed=0")) {
                st.setString(1, uuid.toString());
                try (var rs = st.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals("Cosmétique", rs.getString(1));
                    assertFalse(rs.next());
                }
            }
        }
    }

    @Test void adminSettingsSurviveReconnectAndRejectStaleWrites() throws Exception {
        var defaults = java.util.Map.of("bump","1","warn","1","mute","2","kick","3","ban","4");
        var first = new BotControls(998L, defaults);
        var second = new BotControls(998L, defaults);
        var initial = first.state();
        var disabled = initial.edit(BotControls.Section.BUMP,java.util.Map.of("bump","non"));
        try (var db=pool.getConnection()) {
            assertTrue(first.save(db,initial,disabled));
        }
        try (var db=pool.getConnection()) {
            assertFalse(second.save(db,initial,disabled));
            assertFalse(second.refresh(db).on("bump"));
            assertTrue(new BotControls(997L,defaults).refresh(db).on("bump"));
            var updated=disabled.edit(BotControls.Section.PING,java.util.Map.of("mentions","8"));
            assertTrue(first.save(db,disabled,updated));
            assertFalse(second.save(db,disabled,disabled.edit(BotControls.Section.BUMP,java.util.Map.of("bump","oui"))));
            assertEquals(8,second.state().number("mentions"));
            assertFalse(second.state().on("bump"));
            assertTrue(second.save(db,updated,updated.edit(BotControls.Section.BUMP,java.util.Map.of("bump","oui"))));
            assertTrue(first.refresh(db).on("bump"));
        }
    }

    @Test void reconnectDoesNotStripRelinkedAccount() throws Exception {
        var uuid=player("RoleRecovery",0);
        bind(uuid,"before");
        bind(uuid,"after");
        try (var db=pool.getConnection()) {
            var job = RoleCleanup.reserve(db,100).stream().filter(j -> j.discord().equals("before")).findFirst().orElseThrow();
            assertTrue(RoleCleanup.pending(db,job));
            replace(db,sqlite,uuid.toString(),new Account("before","RoleRecovery",null),CLOCK);
            assertFalse(RoleCleanup.pending(db,job));
            assertTrue(RoleCleanup.reserve(db,101).stream().anyMatch(j -> j.discord().equals("after")));
        }
    }

    @Test void moderationPeriodIsPrivateAndScoped() throws Exception {
        try (var db = pool.getConnection()) {
            long now = CLOCK.millis();
            String[] sources = {"AUTO","DISCORD","MINECRAFT","TICKET","TICKET","AUTO","DISCORD","AUTO"};
            String[] results = {"Confirmé","MP non remis","Relais jeu","Ouvert","Fermé","En attente","Confirmé","Confirmé"};
            for (int i = 0; i < sources.length; i++) {
                new SupportHistory.Entry("dash-" + i, i == 6 ? "other" : "dashboard", i == 5 ? "bob" : "alice",
                        sources[i], "actor", "test", "secret", results[i], now - (i == 7 ? 86_400_000L : 0)).append(db);
            }
            var summary = SupportHistory.summary(db, "dashboard", 1, now);
            assertEquals(new SupportHistory.Summary(2, 1, 1, 1, 1, 1, 2, 1), summary);
            assertFalse(summary.describe(1).contains("secret"));
            assertThrows(IllegalArgumentException.class, () -> SupportHistory.summary(db, "dashboard", 31, now));
        }
    }

    @Test void warpMigrationIsRepeatableAndPreservesLegacyDefaults() throws Exception {
        try (var db = pool.getConnection(); var stmt = db.createStatement()) {
            stmt.execute("CREATE TABLE warps (id INTEGER PRIMARY KEY, name VARCHAR(32))");
            stmt.execute("INSERT INTO warps VALUES (1,'legacy')");
            WarpSchema.migrate(db);
            WarpSchema.migrate(db);
            try (var row = stmt.executeQuery("SELECT pvp_radius FROM warps WHERE id=1")) {
                assertTrue(row.next());
                assertEquals(0, row.getInt(1));
            }
        }
    }

    @Test void boardIgnoresStaleUpdatesAndExpires() throws Exception {
        try (var db = pool.getConnection()) {
            assertTrue(ChallengeBoard.publish(db, 100, "en cours", 100, 200));
            assertTrue(ChallengeBoard.publish(db, 100, "final", 120, 300));
            assertFalse(ChallengeBoard.publish(db, 100, "retard", 110, 200));
            assertTrue(ChallengeBoard.read(db, 100, 210).startsWith("final"));
            assertFalse(ChallengeBoard.read(db, 101, 210).contains("final"));
            assertFalse(ChallengeBoard.read(db, 100, 300).contains("final"));
        }
    }

    @Test void mutualPoolConservesCantoxAndSettlesOnce() throws Exception {
        UUID admin = UUID.randomUUID(), a = player("alice",100), b = player("bob",100), c = player("celine",100);
        try (var db = pool.getConnection()) {
            EventBets.create(db, admin, "finale", "team", "Bleu", "Rouge", 5);
            assertTrue(EventBets.stake(db, admin, "finale", "Bleu", 1).contains("organisateur"));
            assertTrue(EventBets.stake(db, b, "finale", "Rouge", 200).contains("insuffisant"));
            assertTrue(EventBets.stake(db, b, "finale", "Vert", 1).contains("Choisis"));
        }
        var submissions = race(i -> () -> {
            try (var db = pool.getConnection()) {
                return EventBets.stake(db, a, "FINALE", "bleu", 2);
            }
        });
        assertEquals(1, submissions.stream().filter(s -> s.contains("enregistrée")).count());
        assertEquals(98, balance(a));
        try (var db = pool.getConnection()) {
            EventBets.stake(db, b, "finale", "Bleu", 1);
            EventBets.stake(db, c, "finale", "Rouge", 4);
            assertTrue(EventBets.list(db, null, null).contains("7 Cantox"));
            assertTrue(EventBets.settle(db, admin, "finale", "Bleu").contains("Ferme"));
            EventBets.close(db, "finale");
            assertTrue(EventBets.stake(db, UUID.randomUUID(), "finale", "Bleu", 100).contains("fermées"));
            assertTrue(EventBets.settle(db, a, "finale", "Bleu").contains("arbitrer"));
        }
        var payouts = race(i -> () -> {
            try (var db = pool.getConnection()) {
                return EventBets.settle(db, admin, "finale", "Bleu");
            }
        });
        assertEquals(1, payouts.stream().filter(s -> s.contains("répartis")).count());
        assertEquals(103, balance(a));
        assertEquals(101, balance(b));
        assertEquals(96, balance(c));
        try (var db = pool.getConnection()) {
            assertTrue(EventBets.list(db, "finale", a).contains("reçu 5"));
            assertFalse(EventBets.list(db, "finale", null).contains("reçu"));
        }
    }

    @Test void rollbackAndRefund() throws Exception {
        UUID admin = UUID.randomUUID(), full = player("max",5000), other = player("other",100);
        try (var db = pool.getConnection()) {
            EventBets.create(db, admin, "duel", "pvp", "aa", "bb", 1);
            EventBets.stake(db, full, "duel", "aa", 10);
            EventBets.stake(db, other, "duel", "bb", 15);
            EventBets.close(db, "duel");
            assertThrows(SQLException.class, () -> EventBets.settle(db, admin, "duel", "aa"));
            assertTrue(EventBets.settle(db, admin, "duel", null).contains("remboursés"));
            EventBets.create(db, admin, "war", "guerre", "aa", "bb", 1);
            EventBets.stake(db, other, "war", "bb", 10);
            BotStore.update(db, "UPDATE event_bets SET closes_ms=0 WHERE code='war'");
            assertTrue(EventBets.stake(db, full, "war", "aa", 10).contains("fermées"));
            assertTrue(EventBets.settle(db, admin, "war", "aa").contains("remboursés"));
        }
        assertEquals(5000, balance(full));
        assertEquals(100, balance(other));
    }

    @Test void concurrentMarketsShareOneBalance() throws Exception {
        UUID admin = UUID.randomUUID(), bettor = player("shared", 100);
        try (var db = pool.getConnection()) {
            for (int i = 0; i < 2; i++)
                EventBets.create(db, admin, "pool" + i, "tournoi", "red", "blue", 5);
        }
        var result = race(i -> () -> {
            try (var db = pool.getConnection()) {
                return EventBets.stake(db, bettor, "pool" + i, "red", 75);
            }
        });
        assertEquals(1, result.stream().filter(s -> s.contains("enregistrée")).count());
        assertEquals(25, balance(bettor));
        try (var db = pool.getConnection()) {
            for (int i = 0; i < 2; i++) EventBets.settle(db, admin, "pool" + i, null);
        }
        assertEquals(100, balance(bettor));
    }

    @Test void simultaneousCancellationAndStakeCannotLoseMoney() throws Exception {
        UUID admin = UUID.randomUUID(), bettor = player("refund", 1000);
        try (var db = pool.getConnection()) {
            EventBets.create(db, admin, "race", "pvp", "aa", "bb", 3);
            assertTrue(EventBets.stake(db, bettor, "race", "aa", 0).contains("Mise de"));
            assertTrue(EventBets.stake(db, bettor, "race", "aa", 1001).contains("Mise de"));
        }
        race(i -> () -> {
            try (var db = pool.getConnection()) {
                return i == 0 ? EventBets.stake(db, bettor, "race", "aa", 1000)
                        : EventBets.settle(db, admin, "race", null);
            }
        });
        assertEquals(1000, balance(bettor));
        try (var db = pool.getConnection()) {
            assertTrue(EventBets.list(db, "race", bettor).contains("remboursé"));
            assertTrue(EventBets.create(db, admin, "RACE", "pvp", "aa", "bb", 3).contains("déjà"));
            assertTrue(EventBets.stake(db, bettor, "race", "aa", 1).contains("fermées"));
            assertTrue(EventBets.settle(db, admin, "race", "aa").contains("traité"));
        }
    }

    @Test void migrationRetainsModerationAndBetReceipts() throws Exception {
        UUID admin = UUID.randomUUID(), bettor = player("restart", 600);
        try (var db = pool.getConnection()) {
            new SupportHistory.Entry("persist", "legacy", "subject", "AUTO", "bot", "test",
                    "test", "Confirmé", CLOCK.millis()).append(db);
            EventBets.create(db, admin, "persist", "team", "North", "South", 5);
            EventBets.stake(db, bettor, "persist", "North", 250);
            BotStore.initialize(db);
            assertEquals(1, SupportHistory.summary(db, "legacy", 7, CLOCK.millis()).confirmed());
            assertTrue(EventBets.list(db, "persist", bettor).contains("mise 250"));
            assertFalse(EventBets.list(db, "persist", UUID.randomUUID()).contains("mise 250"));
            EventBets.settle(db, admin, "persist", null);
            BotStore.initialize(db);
            assertTrue(EventBets.list(db, "persist", bettor).contains("reçu 250"));
        }
        assertEquals(600, balance(bettor));
    }
}
