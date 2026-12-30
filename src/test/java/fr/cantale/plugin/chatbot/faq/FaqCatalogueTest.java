package fr.cantale.plugin.chatbot.faq;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class FaqCatalogueTest {
    private final FaqRepository repo = new FaqRepository(Path.of("src/main/resources/faq.yml").toFile());
    private final FaqConfig config = repo.loadAndGetConfig();
    private final List<FaqEntry> entries = repo.getEntries();

    private final FaqMatcher forward = new FaqMatcher(entries);
    private final FaqMatcher backward = new FaqMatcher(entries.reversed());

    private String match(String input, boolean automatic, boolean reverse) {
        String text = FaqNormalizer.stripPolitenessWords(FaqNormalizer.normalize(input));
        if (automatic && (!FaqQuestionDetector.solicitsHelp(text) || (config.isRequireQuestionMarker() && !FaqQuestionDetector.isQuestion(text))
                || (config.isRequireExplicitQuestion() && !FaqQuestionDetector.isExplicitQuestion(text)))) return "";
        var result = (reverse ? backward : forward).rank(text, config.getConfidenceThreshold(), null).answer();
        return result == null ? "" : result.getId();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ?", "?"})
    void catalogDoesNotRegress(String suffix) {
        int wrong = 0, missing = 0, unstable = 0;
        Set<String> ids = new HashSet<>();
        for (var entry : entries) {
            assertTrue(ids.add(entry.getId()), entry.getId());
            assertFalse(entry.getResponse().isBlank());
            assertFalse(entry.getTriggers().isEmpty());
            for (String trigger : entry.getTriggers()) {
                String question = trigger + suffix;
                String id = match(question, false, false);
                if (suffix.isEmpty() && !entry.getId().equals(id)) System.out.println(trigger + " -> " + id);
                if (id.isEmpty()) missing++;
                else if (!entry.getId().equals(id)) wrong++;
                if (!id.equals(match(question, false, true))) unstable++;
            }
        }
        String report = "Suffixe [" + suffix + "] écarts=" + wrong + ", absents=" + missing + ", instables=" + unstable;
        System.out.println(report);
        assertTrue(entries.size() >= 66);
        assertEquals(0, missing + wrong + unstable, report);
    }

    @Test
    void referenceAndReservedSample() throws Exception {
        Path dir = Path.of("src/test/resources/bots");
        Set<String> questions = new HashSet<>();
        Map<Character, Integer> counts = new HashMap<>();
        for (var line : Files.readAllLines(dir.resolve("reference.tsv"))) {
            var fields = line.split("\t");
            assertTrue(questions.add(fields[2]));
            char group = fields[0].charAt(0);
            String answer = match(fields[2], group != 'D', false);
            boolean ok = group == 'B' || group == 'C' ? answer.isEmpty() : fields[1].equals(answer);
            if (!ok) System.out.println("Écart " + fields[0] + " " + answer);
            if (ok) counts.merge(group, 1, Integer::sum);
        }
        assertEquals(70, questions.size());
        assertEquals(Map.of('A', 40, 'B', 10, 'C', 10, 'D', 10), counts);
        // La série de validation initiale est désormais rejouée comme test de régression.
        int social = 0, unclear = 0;
        for (String line : Files.readAllLines(dir.resolve("validation.txt"))) {
            String[] row = line.split("[|]");
            assertEquals(3, row.length);
            if (row[0].equals("silence")) social += 2;
            else if (row[0].equals("choix")) unclear += 2;
            else assertTrue(entries.stream().anyMatch(e -> e.getId().equals(row[0])), row[0]);
            for (int i = 1; i < 3; i++) assertTrue(questions.add(row[i]), row[i]);
        }
        assertEquals(270, questions.size());
        assertEquals(50, social);
        assertEquals(50, unclear);
    }

    @Test
    void reservedSampleQualityFloor() throws Exception {
        var core = new FaqCore(repo);
        int socialReplies = 0, arbitrary = 0, correct = 0, wrong = 0, direct = 0, directWrong = 0;
        for (String line : Files.readAllLines(Path.of("src/test/resources/bots/validation.txt"))) {
            var fields = line.split("[|]");
            for (int i = 1; i < fields.length; i++) {
                String expected = fields[0];
                var reply = core.automatic(fields[i], "sample", null);
                if (reply != null) core.finish(reply, false); // chaque question simule une conversation indépendante
                if ("silence".equals(expected)) {
                    if (reply != null) socialReplies++;
                } else if ("choix".equals(expected)) {
                    if (reply != null) arbitrary++;
                } else {
                    if (reply != null) {
                        if (expected.equals(reply.entry().getId())) correct++;
                        else wrong++;
                    }
                    var result = core.lookup(fields[i], null).answer();
                    if (result != null) {
                        if (expected.equals(result.getId())) direct++;
                        else directWrong++;
                    }
                }
            }
        }
        String report = "200 messages · chat correct=" + correct + ", erreur=" + wrong
                + ", intrusions=" + socialReplies + ", arbitraires=" + arbitrary
                + ", recherche correcte=" + direct + ", erreur=" + directWrong;
        System.out.println(report);
        // Planchers du second passage après correction. La bêta exige de nouveaux exemples.
        assertEquals(0, socialReplies, report);
        assertTrue(correct >= 97 && wrong == 0 && arbitrary == 0, report);
        assertTrue(direct == 100 && directWrong == 0, report);
    }
}
