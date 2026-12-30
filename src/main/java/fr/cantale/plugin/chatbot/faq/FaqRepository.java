package fr.cantale.plugin.chatbot.faq;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.logging.Logger;

/**
 * Charge et recharge la base de connaissances faq.yml.
 */
public class FaqRepository {

    private final Logger logger = Logger.getLogger(FaqRepository.class.getName());
    private final File file;

    public record Snapshot(FaqConfig config, List<FaqEntry> entries, FaqMatcher matcher, String source) {}

    private volatile Snapshot current = new Snapshot(new FaqConfig(new YamlConfiguration()),
            List.of(), new FaqMatcher(List.of()), "");

    public FaqRepository(File file) {
        this.file = file;
    }

    public Snapshot snapshot() { return current; }

    public synchronized void load() {
        try {
            current = parse(Files.readString(file.toPath()));
        } catch (Exception ex) {
            throw new IllegalArgumentException("FAQ illisible ou invalide. Version précédente conservée.", ex);
        }
    }

    private Snapshot parse(String source) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.loadFromString(source);
        List<FaqEntry> entries = List.copyOf(loadEntries(yaml));
        if (entries.stream().noneMatch(FaqEntry::isEnabled)) throw new IllegalArgumentException("FAQ vide");
        Set<String> ids = new HashSet<>();
        for (var entry : entries) {
            if (!entry.getId().matches("[a-z0-9_-]{1,64}") || !ids.add(entry.getId())
                    || entry.getTitle().isBlank() || entry.getTitle().length() > 80 || entry.getCategory().isBlank()
                    || entry.getResponse().isBlank() || entry.getResponse().length() > 3500
                    || entry.getTriggers().isEmpty() || entry.getTriggers().stream().anyMatch(t ->
                        t.isBlank() || t.length() > 512 || FaqNormalizer.normalize(t).isBlank())
                    || entry.getDiscordChannels().stream().anyMatch(id -> !id.matches("[1-9][0-9]{0,18}") || Long.parseLong(id) <= 0))
                throw new IllegalArgumentException("Entrée FAQ incorrecte ou en double");
        }
        if (yaml.contains("settings") && !yaml.isConfigurationSection("settings"))
            throw new IllegalArgumentException("Paramètres FAQ invalides");
        for (String key : List.of("require-question-marker", "require-explicit-question", "reply-in-public")) {
            String path = "settings." + key;
            if (yaml.contains(path) && !yaml.isBoolean(path)) throw new IllegalArgumentException(path);
        }
        if (yaml.contains("settings.confidence-threshold")) {
            Object value = yaml.get("settings.confidence-threshold");
            if (!(value instanceof Number n) || !Double.isFinite(n.doubleValue())
                    || n.doubleValue() < 0 || n.doubleValue() > 100)
                throw new IllegalArgumentException("Seuil FAQ invalide");
        }
        if (yaml.contains("settings.cooldown-seconds")) parseInt(yaml.get("settings.cooldown-seconds"));
        var config = new FaqConfig(yaml);
        if (yaml.contains("settings.discord-channels") && (!yaml.isList("settings.discord-channels")
                || config.getDiscordChannels().stream().anyMatch(id -> id <= 0)
                || config.getDiscordChannels().size() != yaml.getList("settings.discord-channels").size()))
            throw new IllegalArgumentException("Salons FAQ invalides");
        return new Snapshot(config, entries, new FaqMatcher(entries), source);
    }

    /** Sérialise les deux interfaces staff, garde l'historique et refuse un fichier modifié hors du plugin. */
    public synchronized String administer(String action, String id, String triggers, String response) {
        try {
            if ("reload".equals(action)) {
                load();
                return "FAQ rechargée (" + current.entries().size() + " fiches).";
            }
            if (!Set.of("add", "remove", "preview").contains(action) || !id.matches("[a-z0-9_-]{1,64}"))
                return "Action ou identifiant invalide.";
            String original = current.source();
            var yaml = new YamlConfiguration();
            yaml.loadFromString(original);
            List<Map<String,Object>> rows = new ArrayList<>();
            for (var row : yaml.getMapList("entries")) {
                Map<String,Object> fields = new LinkedHashMap<>();
                row.forEach((key, value) -> fields.put(key.toString(), value));
                rows.add(fields);
            }
            var item = rows.stream().filter(row -> id.equals(row.get("id"))).findFirst().orElse(null);
            if ("remove".equals(action)) {
                if (item == null) return "Fiche inconnue.";
                item.put("enabled", false);
            } else {
                if (triggers.isBlank() || response.isBlank()) return "Précise les formulations et la réponse.";
                if (item == null) {
                    item = new LinkedHashMap<>();
                    item.put("id", id);
                    rows.add(item);
                }
                item.put("triggers", Arrays.stream(triggers.split("[,;]")).map(String::strip)
                        .filter(t -> !t.isEmpty()).distinct().toList());
                item.put("response", response);
                item.put("enabled", true);
            }
            yaml.set("entries", rows);
            String next = yaml.saveToString();
            Snapshot candidate = parse(next);
            if ("preview".equals(action)) return "Aperçu de " + id + " — " + response;
            var path = file.toPath();
            if (!Files.readString(path).equals(original)) return "Fichier modifié. Recharge la FAQ avant de continuer.";
            String rev = System.currentTimeMillis() + "-" + UUID.randomUUID();
            Files.copy(path, path.resolveSibling("faq.yml." + rev + ".bak"));
            var staged = path.resolveSibling("faq.yml." + rev + ".pending");
            Files.writeString(staged, next, java.nio.file.StandardOpenOption.CREATE_NEW);
            Files.move(staged, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            current = candidate;
            return "FAQ mise à jour pour " + id + ".";
        } catch (Exception error) {
            logger.warning("Publication FAQ refusée (" + error.getClass().getSimpleName() + ").");
            return "FAQ invalide ou inaccessible. Version précédente conservée.";
        }
    }

    private List<FaqEntry> loadEntries(FileConfiguration yaml) {
        List<FaqEntry> result = new ArrayList<>();
        if (!yaml.isList("entries")) {
            logger.warning("faq.yml ne contient pas de section 'entries'.");
            return result;
        }

        List<?> rawEntries = yaml.getList("entries");
        for (Object obj : rawEntries) {
            if (!(obj instanceof java.util.Map<?, ?> rawMap)) throw new IllegalArgumentException();
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> map = (java.util.Map<String, Object>) rawMap;

            String id = String.valueOf(map.getOrDefault("id", ""));
            if (id.isBlank() || !(map.get("response") instanceof String)
                    || (map.containsKey("discord-channels") && !(map.get("discord-channels") instanceof List<?>)))
                throw new IllegalArgumentException();

            List<String> triggers = new ArrayList<>();
            Object triggersObj = map.get("triggers");
            if (triggersObj instanceof List<?> list) {
                for (Object t : list) {
                    if (t == null) throw new IllegalArgumentException("Formulation absente");
                    triggers.add(String.valueOf(t));
                }
            }

            String response = String.valueOf(map.getOrDefault("response", ""));
            int cooldown = parseInt(map.getOrDefault("cooldown-seconds", 0));
            List<String> channels = new ArrayList<>();
            Object channelsObj = map.get("discord-channels");
            if (channelsObj instanceof List<?> list) {
                for (Object c : list) {
                    if (c == null) throw new IllegalArgumentException("Salon absent");
                    channels.add(String.valueOf(c));
                }
            }
            String flag = String.valueOf(map.getOrDefault("enabled", "true"));
            if (!flag.equalsIgnoreCase("true") && !flag.equalsIgnoreCase("false"))
                throw new IllegalArgumentException("État FAQ invalide");
            boolean enabled = Boolean.parseBoolean(flag);

            result.add(new FaqEntry(id, triggers, response, cooldown, channels, enabled,
                    String.valueOf(map.getOrDefault("title", id.replace('_', ' '))),
                    String.valueOf(map.getOrDefault("category", "Autres"))));
        }

        return result;
    }

    private int parseInt(Object value) {
        int seconds = Integer.parseInt(String.valueOf(value));
        if (seconds < 0) throw new IllegalArgumentException("Délai négatif");
        return seconds;
    }

    public FaqConfig loadAndGetConfig() {
        load();
        return current.config();
    }

    public FaqConfig getConfig() {
        return current.config();
    }

    public List<FaqEntry> getEntries() {
        return current.entries();
    }
}
