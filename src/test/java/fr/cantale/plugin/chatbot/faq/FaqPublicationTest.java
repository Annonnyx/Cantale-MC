package fr.cantale.plugin.chatbot.faq;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FaqPublicationTest {
    private static final Path FILE = Path.of("src/main/resources/faq.yml");

    @Test
    void publicationRetainsLastValidStateAndStaffHistory() throws Exception {
        Path file = Files.copy(FILE, Files.createTempDirectory("cantale-catalogue").resolve("faq.yml"));
        var repo = new FaqRepository(file.toFile());
        repo.load();
        var initial = repo.snapshot();
        assertTrue(repo.administer("preview", "extra", "sujet unique", "Réponse").contains("Aperçu"));
        assertSame(initial, repo.snapshot());
        assertEquals(Files.readString(FILE), Files.readString(file));
        assertTrue(repo.administer("add", "extra", "sujet unique", "Réponse").contains("mise à jour"));
        var core = new FaqCore(repo);
        assertEquals("Réponse", core.lookup("extra", null).answer().getResponse());
        assertTrue(repo.administer("remove", "extra", "", "").contains("mise à jour"));
        assertNull(core.lookup("extra", null).answer());
        assertEquals(initial.entries().size() + 1, repo.getEntries().size());
        try (var files = Files.list(file.getParent())) {
            assertEquals(2, files.filter(f -> f.toString().endsWith(".bak")).count());
        }
        var good = repo.snapshot();
        Files.writeString(file, "entries: []");
        assertTrue(repo.administer("add", "autre", "bonjour", "X").contains("modifié"));
        assertThrows(IllegalArgumentException.class, repo::load);
        assertSame(good, repo.snapshot());
        assertEquals("entries: []", Files.readString(file));
    }

    @Test
    void exactCommandBeforeAliases() {
        var repo = new FaqRepository(FILE.toFile());
        repo.load();
        var core = new FaqCore(repo);
        assertEquals("couronnes", core.lookup("/boutique", null).answer().getId());
        assertEquals("shop", core.lookup("/shop", null).answer().getId());
        assertEquals("royaume_create", core.lookup("/f create", null).answer().getId());
        assertEquals("teleport_home", core.lookup("/home", null).answer().getId());
        assertEquals("royaume_home", core.lookup("/r home", null).answer().getId());
        assertEquals("link", core.lookup("/link", null).answer().getId());
        assertEquals("unlink", core.lookup("/unlink", null).answer().getId());
        assertTrue(core.lookup("Où est la boutique ?", null).clarify());
    }

    @Test
    void restrictedEntriesAreExcludedBeforeRanking() {
        var restricted = new FaqEntry("special", List.of("achat spécial"), "a", 0, List.of("1"), true);
        var disabled = new FaqEntry("hidden", List.of("achat spécial"), "b", 0, List.of(), false);
        var matcher = new FaqMatcher(List.of(disabled, restricted));
        assertNull(matcher.rank("achat special", 70, "2").answer());
        assertSame(restricted, matcher.rank("achat special", 70, "1").answer());
    }

    @Test
    void channelBudgetRetryAndDirectLookup() {
        var repo = new FaqRepository(FILE.toFile());
        repo.load();
        var core = new FaqCore(repo);
        String question = "Comment créer un royaume ?";
        var first = core.automatic(question, "a", "1");
        assertNotNull(first);
        assertNull(core.automatic(question, "b", "1"));
        assertNotNull(core.automatic(question, "a", "2"));
        core.finish(first, false);
        var next = core.automatic(question, "a", "1");
        assertNotNull(next);
        core.finish(next, true);
        assertNull(core.automatic(question, "a", "1"));
        assertEquals("royaume_create", core.lookup("Créer un royaume", "1").answer().getId());
        assertTrue(core.lookup("Comment vendre ?", null).clarify());
        assertNull(core.automatic("Comment vendre ?", "a", null));
        repo.load();
        assertFalse(core.current(first));
    }

    @Test
    void lateAcknowledgementCannotReleaseAnotherSend() {
        class ManualClock extends Clock {
            long now;
            public ZoneId getZone() { return ZoneOffset.UTC; }
            public Clock withZone(ZoneId zone) { return Clock.fixed(instant(), zone); }
            public Instant instant() { return Instant.ofEpochMilli(now); }
        }
        var clock = new ManualClock();
        var limit = new FaqCooldownManager(clock);
        var old = limit.reserve("one", 30);
        clock.now = 15000;
        var current = limit.reserve("one", 30);
        assertNotNull(current);
        limit.finish(old, false);
        assertNull(limit.reserve("one", 30));
        limit.finish(current, true);
        clock.now = 44999;
        assertNull(limit.reserve("one", 30));
        clock.now++;
        assertNotNull(limit.reserve("one", 30));
    }
}
