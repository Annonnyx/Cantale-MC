package fr.cantale.plugin.discord;

import java.sql.DriverManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DiscordRouteTest {
    private static class TestClock extends Clock {
        long now = 0;
        public ZoneId getZone() { return ZoneId.of("UTC"); }
        public Clock withZone(ZoneId zone) { return Clock.fixed(instant(), zone); }
        public Instant instant() { return Instant.ofEpochMilli(now); }
    }

    @Test
    void publicRequiresExplicitRoute() {
        for (String line : new String[]{"Alice texte", "mp Alice", "msg", "inconnu", "public", "reply abc"}) {
            assertEquals(DiscordMessageRoute.Kind.HELP, DiscordMessageRoute.parse(line.split(" ")).kind());
        }
        assertEquals(DiscordMessageRoute.Kind.PUBLIC, DiscordMessageRoute.parse("public bonjour".split(" ")).kind());
        assertEquals(DiscordMessageRoute.Kind.PRIVATE, DiscordMessageRoute.parse("mp personne coucou".split(" ")).kind());
    }

    @Test
    void twoCorrespondentsAndExpiry() {
        var clock = new TestClock();
        var replies = new PrivateReplies(clock);
        UUID player = UUID.randomUUID();
        String key = replies.issue(player, "123").toString();
        String other = replies.issue(player, "456").toString();
        assertNull(replies.resolve(UUID.randomUUID(), key));
        assertNull(replies.resolve(player, "ancienne-commande"));
        assertEquals("456", replies.resolve(player, other));
        assertEquals("123", replies.resolve(player, key));
        assertNull(replies.resolveDiscord("456", key));
        assertEquals(player, replies.resolveDiscord("123", key));
        clock.now = 600_000;
        assertNull(replies.resolveDiscord("123", key));
        assertNull(replies.resolve(player, key));
    }

    @Test
    void ambiguousNameAndMissingLinkStayPrivate() throws Exception {
        try (var db = DriverManager.getConnection("jdbc:sqlite::memory:"); var s = db.createStatement()) {
            s.execute("CREATE TABLE players(uuid TEXT,username TEXT)");
            s.execute("CREATE TABLE discord_links(uuid TEXT,discord_id TEXT,discord_username TEXT,discord_display_name TEXT)");
            s.execute("INSERT INTO players VALUES('A','Lou')");
            s.execute("INSERT INTO discord_links VALUES('A','1','luc','Luc'),('B','2','lea','Lou')");
            assertNull(DiscordMessageRoute.uniqueRecipient(db, "lou"));
            assertNull(DiscordMessageRoute.uniqueRecipient(db, "inconnu"));
            assertEquals("2", DiscordMessageRoute.uniqueRecipient(db, "@Lea"));
            assertEquals("1", DiscordMessageRoute.uniqueRecipient(db, "luc"));
        }
    }

    @Test
    void independentMessagesAndRestart() throws Exception {
        var clock = new TestClock();
        var delivery = new DiscordDelivery(clock);
        assertTrue(delivery.accept(111));
        assertTrue(delivery.accept(222));
        assertFalse(delivery.accept(111));
        clock.now = 300_000;
        assertTrue(delivery.accept(111));
        try (var db = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DiscordDelivery.initialize(db);
            DiscordDelivery.saveRaid(db, true, 1, 200);
            DiscordDelivery.saveRaid(db, true, 1, 100);
            assertTrue(DiscordDelivery.claim(db, 100, 0));
            DiscordDelivery.initialize(db);
            assertEquals(200, DiscordDelivery.raidUntil(db, 1));
            assertEquals(0, DiscordDelivery.raidUntil(db, 2));
            assertFalse(DiscordDelivery.claim(db, 100, 1));
            DiscordDelivery.purgeExpired(db, 200);
            assertEquals(0, DiscordDelivery.raidUntil(db, 1));
            assertFalse(DiscordDelivery.claim(db, 100, 201));
        }
    }
}
