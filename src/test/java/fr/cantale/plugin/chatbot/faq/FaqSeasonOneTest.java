package fr.cantale.plugin.chatbot.faq;

import fr.cantale.plugin.prestige.PrestigeRules;
import fr.cantale.plugin.siege.KingdomHeartManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FaqSeasonOneTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private final FaqRepository repo = new FaqRepository(RESOURCES.resolve("faq.yml").toFile());
    private final FaqConfig settings = repo.loadAndGetConfig();
    private final FaqCore faq = new FaqCore(repo);

    @Test
    void questionsResolveInBothChatsAndInDirectSearch() {
        var questions = Map.ofEntries(
                Map.entry("Est-ce qu’on garde les collections à la fin de la saison ?", "collections"),
                Map.entry("Pourquoi mes votes restent dans les collections ?", "collections"),
                Map.entry("Comment réclamer une récompense de collection ?", "collections"),
                Map.entry("Combien de paliers dans les collections de clés ?", "collections_cles"),
                Map.entry("Où voir mes ouvertures de caisses ?", "collections_cles"),
                Map.entry("Quelles collections comptent pour le prestige ?", "collections_prestige"),
                Map.entry("Faut-il réclamer mes paliers pour le prestige ?", "collections_prestige"),
                Map.entry("Que garde-t-on en fin de saison ?", "saison"),
                Map.entry("Comment rejoindre le monde Event ?", "warzone"),
                Map.entry("Est-ce que je peux claim en Warzone ?", "warzone"),
                Map.entry("Comment fonctionne l’armure du Garde ?", "armure_garde"),
                Map.entry("Combien de temps pour piller après la destruction du cœur ?", "coeur_royaume"),
                Map.entry("Où voir mon temps en vocal sur Discord ?", "stats_discord"),
                Map.entry("Comment voir mon classement Discord ?", "stats_discord"));
        for (String channel : new String[]{null, settings.getDiscordChannels().getFirst().toString()}) {
            questions.forEach((question, id) -> {
                var reply = faq.automatic(question, "test", channel);
                assertNotNull(reply, question);
                assertEquals(id, reply.entry().getId(), question);
                assertEquals(reply.entry(), faq.lookup(question, channel).answer(), question);
                faq.finish(reply, false);
            });
        }
    }

    @Test
    void seasonAndCollectionsExplainTheResetInTheMinecraftPreview() {
        var quests = YamlConfiguration.loadConfiguration(RESOURCES.resolve("quests.yml").toFile());
        var season = answer("/saison");
        assertTrue(season.lines().findFirst().orElseThrow().contains(quests.getInt("season.duration-days") + " jours"));
        assertTrue(season.contains("Couronnes") && season.contains("cosmétiques"));
        var collections = answer("/collections");
        var preview = collections.lines().findFirst().orElseThrow();
        assertTrue(preview.contains("/collections") && preview.contains("zéro") && preview.contains("clôture"));
        assertTrue(collections.contains("statistiques") && collections.contains("clés") && collections.contains("spawners"));
        assertEquals(collections, answer("/collection"));
        assertFalse(repo.getEntries().stream().anyMatch(e -> e.getResponse().contains("jamais reset")));
    }

    @Test
    void openingThresholdsMatchThePlayableCollection() {
        var config = YamlConfiguration.loadConfiguration(RESOURCES.resolve("collections.yml").toFile());
        var keys = config.getConfigurationSection("categories.keys");
        assertNotNull(keys);
        var answer = answer("collections_cles");
        var rarities = List.of("VOTE", "RARE", "EPIC", "MYTHIC", "LEGENDARY");
        var labels = List.of("ouvertures de vote", "rares", "épiques", "mythiques", "légendaire");
        assertEquals(rarities, keys.getStringList("keys").stream().filter(key -> !key.equals("TOTAL")).toList());
        for (int i = 0; i < rarities.size(); i++) {
            var tiers = keys.getIntegerList("tiers-by-key." + rarities.get(i));
            assertTrue(answer.contains(tiers.size() + " paliers"), rarities.get(i));
            assertTrue(answer.contains(tiers.getFirst() + " " + labels.get(i)), rarities.get(i));
        }
        assertTrue(answer.contains(keys.getIntegerList("tiers").getFirst() + " ouvertures"));
    }

    @Test
    void rewardsAndSiegeTimesMatchGameRules() {
        var config = YamlConfiguration.loadConfiguration(RESOURCES.resolve("config.yml").toFile());
        assertTrue(answer("/daily").contains(PrestigeRules.DAILY_PLAYER_POINTS + " points"));
        assertTrue(answer("/quetes").contains(PrestigeRules.QUEST_PLAYER_POINTS + " points"));
        assertTrue(answer("/r prestige").contains(PrestigeRules.FACTION_QUEST_KINGDOM_POINTS + " points"));
        assertTrue(answer("/shop siege").contains(config.getInt("siege.duration-minutes") + " minutes"));
        assertTrue(answer("pillage").contains(KingdomHeartManager.BREACH_MS / 60_000 + " minutes"));
    }

    private String answer(String query) {
        var entry = faq.lookup(query, null).answer();
        assertNotNull(entry, query);
        return entry.getResponse();
    }
}
