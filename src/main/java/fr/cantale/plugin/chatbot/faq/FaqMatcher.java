package fr.cantale.plugin.chatbot.faq;

import java.util.*;

/** Index immuable des formulations. Une égalité entre sujets entraîne une clarification. */
public final class FaqMatcher {
    private static final Set<String> GENERIC = Set.of("serveur", "hub", "discord", "version", "minecraft", "jeu");
    private static final Set<String> STOP_WORDS = Set.of(
        "comment", "on", "se", "je", "tu", "il", "elle", "nous", "vous", "ils", "elles",
        "le", "la", "les", "un", "une", "des", "du", "de", "d", "a", "au", "aux",
        "et", "ou", "en", "dans", "pour", "avec", "sur", "par", "est", "sont",
        "faire", "fait", "fais", "peux", "peut", "puis", "quoi", "quel", "quelle",
        "quels", "quelles", "qui", "quand", "pourquoi",
        "c", "ca", "ce", "cet", "cette", "ces", "mon", "ton", "son", "ma", "ta", "sa",
        "mes", "tes", "ses", "y", "me", "te", "moi", "toi", "lui", "leur", "leurs",
        "que", "qu", "ne", "pas", "plus", "tres", "bien", "tout", "tous", "toute",
        "avoir", "etre", "aller", "va", "vais", "vont", "veux", "veut", "voudrais"
    );

    public record MatchResult(FaqEntry entry, double score) {}
    public record Decision(MatchResult first, MatchResult second, boolean clarify) {
        public FaqEntry answer() { return clarify || first == null ? null : first.entry(); }
    }
    private record Trigger(FaqEntry entry, String phrase, Set<String> terms) {}
    private final Map<String, List<Trigger>> index = new HashMap<>();
    private final Map<String, FaqEntry> byId = new TreeMap<>();

    public FaqMatcher(List<FaqEntry> entries) {
        for (FaqEntry entry : entries) {
            if (!entry.isEnabled()) continue;
            byId.put(entry.getId(), entry);
            for (String raw : entry.getTriggers()) {
                String phrase = clean(FaqNormalizer.normalize(raw));
                Trigger trigger = new Trigger(entry, phrase, terms(phrase));
                for (String term : trigger.terms()) {
                    index.computeIfAbsent(term, k -> new ArrayList<>()).add(trigger);
                }
            }
        }
    }

    private static String clean(String normalized) {
        return FaqNormalizer.stripPolitenessWords(normalized).replace("?", "").trim();
    }

    private static Set<String> terms(String text) {
        Set<String> result = new LinkedHashSet<>();
        for (String term : FaqNormalizer.words(text)) {
            if (!STOP_WORDS.contains(term) && (term.length() > 1 || term.equals("r") || term.equals("f")))
                result.add(switch (term) {
                    case "cree", "fonde", "fonder" -> "creer";
                    case "warps" -> "warp";
                    case "homes" -> "home";
                    case "quotidiens", "quotidienne", "quotidiennes" -> "quotidien";
                    case "renforcement", "renforcer" -> "renforce";
                    case "magasin" -> "shop";
                    case "teleportation" -> "teleporter";
                    case "amis" -> "ami";
                    case "relie", "relier", "associer" -> "lier";
                    case "donne" -> "donner";
                    case "sauvegarde" -> "sauvegarder";
                    case "farmer" -> "farm";
                    case "revenir", "revient" -> "retour";
                    default -> term;
                });
        }
        return result;
    }

    public static boolean visible(FaqEntry e, String discordChannel) {
        return e.isEnabled() && (discordChannel == null || e.getDiscordChannels().isEmpty()
                || e.getDiscordChannels().contains(discordChannel));
    }

    public Decision rank(String normalized, double threshold, String discordChannel) {
        if (normalized.length() > 512) return new Decision(null, null, false);
        String text = clean(normalized);
        Set<String> words = terms(text);
        if (words.isEmpty() || words.size() > 40) return new Decision(null, null, false);
        Map<FaqEntry, Double> scores = new HashMap<>();
        Set<Trigger> candidates = new HashSet<>();
        Set<String> corrected = new LinkedHashSet<>();
        for (String word : words) {
            String term = correct(word);
            corrected.add(term);
            candidates.addAll(index.getOrDefault(term, List.of()));
        }
        String padded = " " + text + " ";
        for (Trigger t : candidates) {
            if (!visible(t.entry(), discordChannel)) continue;
            if (t.terms().equals(Set.of("royaume")) && corrected.size() > 1) continue;
            // Une mention isolée de la plateforme ou du lieu ne suffit pas à identifier une action.
            if (t.terms().size() == 1 && !t.phrase().equals(text)) {
                String term = t.terms().iterator().next();
                if (term.equals("commencer") && corrected.size() > 1) continue;
                if (GENERIC.contains(term) && corrected.size() >= (term.equals("serveur") ? 2 : 3)) continue;
            }
            int common = 0;
            for (String term : t.terms()) if (corrected.contains(term)) common++;
            double coverage = (double) common / t.terms().size();
            double relevance = (double) common / corrected.size();
            double score = 65 * coverage + 28 * relevance;
            if (t.phrase().equals(text)) score = 100;
            else if (padded.contains(" " + t.phrase() + " ")) score += Math.min(6, t.terms().size() * 2);
            if (!corrected.equals(words)) score -= 4;
            scores.merge(t.entry(), score, Math::max);
        }
        // Les demandes avec plusieurs destinations ne doivent pas être tranchées par le fichier.
        // Les compléments de lieu et d’action distinguent des commandes voisines.
        // On garde toutes les pistes concurrentes pour permettre une clarification.
        if (scores.values().stream().noneMatch(score -> score >= 100)) {
            for (var hint : HINTS.entrySet()) {
                if (hint.getKey().equals("royaume_create") && !Collections.disjoint(words, KINGDOM_FEATURES)) continue;
                var entry = byId.get(hint.getKey());
                if (entry == null || !visible(entry, discordChannel)) continue;
                if (hint.getValue().stream().anyMatch(words::containsAll)) scores.merge(entry, 96.0, Math::max);
            }
        }
        if (words.contains("site") && words.contains("discord") && (text.contains(" et ") || text.contains(" ou "))) {
            offer(scores, discordChannel, "web", "discord");
        } else if (words.equals(Set.of("coffre")) || words.equals(Set.of("banque", "coffre"))) {
            offer(scores, discordChannel, "royaume_bank", "private_chest");
        } else if (words.equals(Set.of("vendre")) || words.equals(Set.of("acheter"))) {
            offer(scores, discordChannel, "auction", words.contains("vendre") ? "sell" : "shop");
        } else if (words.equals(Set.of("teleporter"))) {
            offer(scores, discordChannel, "teleport_rtp", "teleport_tpa");
        } else if (words.equals(Set.of("boutique"))) {
            offer(scores, discordChannel, "couronnes", "shop");
        } else if (words.equals(Set.of("royaume")) && !text.contains("fait") && !text.contains("faire") && !text.contains("veux")
                && !text.contains("pas de")) {
            offer(scores, discordChannel, "royaume_join", "royaume_create");
        }
        var best = scores.entrySet().stream()
                .map(e -> new MatchResult(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingDouble(MatchResult::score).reversed().thenComparing(m -> m.entry().getId()))
                .limit(2).toList();
        if (best.isEmpty() || best.getFirst().score() < threshold) return new Decision(null, null, false);
        MatchResult first = best.getFirst(), second = best.size() == 2 ? best.getLast() : null;
        return new Decision(first, second, second != null && first.score() - second.score() < 5);
    }

    private static final Set<String> KINGDOM_FEATURES = Set.of("home", "warp", "spawn", "banque", "shop", "coffre", "claim");
    private static final Map<String, List<Set<String>>> HINTS = Map.ofEntries(
            Map.entry("ip", List.of(Set.of("adresse", "jouer"), Set.of("adresse", "connexion"))),
            Map.entry("unlink", List.of(Set.of("detacher", "discord"), Set.of("retirer", "liaison"), Set.of("supprimer", "liaison"))),
            Map.entry("royaume_create", List.of(Set.of("creer", "royaume"))),
            Map.entry("royaume_join", List.of(Set.of("inviter", "royaume"))),
            Map.entry("royaume_spawn", List.of(Set.of("spawn", "royaume"))),
            Map.entry("royaume_warp", List.of(Set.of("warp", "royaume"))),
            Map.entry("royaume_home", List.of(Set.of("home", "royaume"))),
            Map.entry("royaume_claim", List.of(Set.of("proteger", "parcelle"), Set.of("proteger", "territoire"))),
            Map.entry("royaume_war", List.of(Set.of("attaquer", "royaume"), Set.of("declarer", "guerre"))),
            Map.entry("claim_renforce", List.of(Set.of("claim", "renforce"))),
            Map.entry("money", List.of(Set.of("argent", "rapidement"), Set.of("gagner", "argent"))),
            Map.entry("balance", List.of(Set.of("solde", "cantox"), Set.of("argent", "actuel"))),
            Map.entry("daily", List.of(Set.of("cantox", "quotidien"), Set.of("recompense", "quotidien"))),
            Map.entry("sell", List.of(Set.of("vendre", "inventaire"))),
            Map.entry("auction", List.of(Set.of("encheres", "joueurs"), Set.of("ouvrir", "encheres"))),
            Map.entry("teleport_home", List.of(Set.of("home", "personnels"))),
            Map.entry("teleport_tpa", List.of(Set.of("demande", "teleporter"))),
            Map.entry("teleport_rtp", List.of(Set.of("teleporter", "aleatoire"))),
            Map.entry("private_chest", List.of(Set.of("securiser", "coffre"))),
            Map.entry("parrain", List.of(Set.of("parrainer", "joueur")))
    );

    private void offer(Map<FaqEntry, Double> scores, String channel, String... ids) {
        for (String id : ids) {
            var entry = byId.get(id);
            if (entry != null && visible(entry, channel)) scores.put(entry, 100.0);
        }
    }

    // Une faute au maximum, uniquement si la correction est unique et le mot assez long.
    private String correct(String word) {
        if (word.equals("action") || word.length() < 5 || word.length() > 32 || index.containsKey(word)) return word;
        String found = null;
        for (String key : index.keySet()) {
            if (key.length() < 5 || !oneEdit(word, key)) continue;
            if (found != null) return word;
            found = key;
        }
        return found == null ? word : found;
    }

    private static boolean oneEdit(String a, String b) {
        if (a.length() > b.length()) return oneEdit(b, a);
        if (b.length() - a.length() > 1) return false;
        int i = 0, j = 0;
        boolean changed = false;
        while (i < a.length()) {
            if (a.charAt(i) != b.charAt(j)) {
                if (changed) return false;
                changed = true;
                if (a.length() != b.length()) { j++; continue; }
            }
            i++;
            j++;
        }
        return true;
    }

    public static MatchResult findBestMatch(String normalizedMessage, List<FaqEntry> entries, double threshold) {
        Decision result = new FaqMatcher(entries).rank(normalizedMessage, threshold, null);
        return result.clarify() ? null : result.first();
    }
}
