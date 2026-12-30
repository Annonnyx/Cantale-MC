package fr.cantale.plugin.chatbot.faq;

import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class FaqCore {
    public record Reply(FaqEntry entry, boolean broadcast, FaqCooldownManager.Reservation lease,
                        FaqCooldownManager.Reservation channelLease, FaqRepository.Snapshot snapshot) {}
    // Une commande explicitement saisie garde son sens avant expansion des synonymes.
    private static final Map<String, String> COMMANDS = Map.ofEntries(
            Map.entry("/boutique", "couronnes"), Map.entry("/shop", "shop"), Map.entry("/sell", "sell"),
            Map.entry("/rshop", "rshop"), Map.entry("/home", "teleport_home"), Map.entry("/warp", "teleport_warp"),
            Map.entry("/spawn", "teleport_spawn"), Map.entry("/link", "link"), Map.entry("/unlink", "unlink"),
            Map.entry("/r home", "royaume_home"), Map.entry("/r warp", "royaume_warp"),
            Map.entry("/r spawn", "royaume_spawn"), Map.entry("/r create", "royaume_create"),
            Map.entry("/r claim", "royaume_claim"), Map.entry("/r accept", "royaume_join"),
            Map.entry("/r invite", "royaume_join"), Map.entry("/r bank", "royaume_bank"),
            Map.entry("/r war", "royaume_war"));
    private final FaqRepository repository;
    private final FaqCooldownManager cooldown = new FaqCooldownManager(Clock.systemUTC());
    private final FaqFeedback feedback = new FaqFeedback(Clock.systemUTC());
    public FaqFeedback feedback() { return feedback; }
    private final FaqLogger logger = new FaqLogger();

    FaqCore(FaqRepository repository) {
        this.repository = repository;
    }

    /** Le service autonome possède son propre dossier de données. */
    public FaqCore(File folder) {
        repository = new FaqRepository(new File(folder, "faq.yml"));
        repository.load();
    }

    public FaqCore(JavaPlugin plugin) {
        repository = new FaqRepository(new File(plugin.getDataFolder(), "faq.yml"));
        try {
            repository.load();
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("[FAQ] Fichier invalide. Corriger puis utiliser /faq reload.");
        }
    }

    public String administer(String action, String id, String triggers, String response) {
        return repository.administer(action, id.toLowerCase(Locale.ROOT), triggers, response);
    }

    public Reply automatic(String message, String author, String discordChannel) {
        if (message == null || message.length() > 512 || message.stripLeading().startsWith("/")) return null;
        String text = FaqNormalizer.stripPolitenessWords(FaqNormalizer.normalize(message));
        var state = repository.snapshot();
        var config = state.config();
        if (!FaqQuestionDetector.solicitsHelp(text)
                || (config.isRequireQuestionMarker() && !FaqQuestionDetector.isQuestion(text))
                || (config.isRequireExplicitQuestion() && !FaqQuestionDetector.isExplicitQuestion(text))) return null;
        FaqEntry entry = state.matcher().rank(text, config.getConfidenceThreshold(), discordChannel).answer();
        if (entry == null) {
            logger.logUnmatched(discordChannel == null ? "minecraft" : "discord");
            return null;
        }
        int seconds = entry.getCooldownSeconds() > 0 ? entry.getCooldownSeconds() : config.getCooldownSeconds();
        var lease = cooldown.reserve(discordChannel + "/" + author + "/" + entry.getId(), seconds);
        if (lease == null) return null;
        boolean broadcast = discordChannel != null || config.isReplyInPublic();
        var channelLease = broadcast ? cooldown.reserve("channel/" + discordChannel, 3) : null;
        if (broadcast && channelLease == null) {
            cooldown.finish(lease, false);
            return null;
        }
        return new Reply(entry, broadcast, lease, channelLease, state);
    }

    public boolean current(Reply reply) { return reply.snapshot() == repository.snapshot(); }

    public void finish(Reply reply, boolean success) {
        cooldown.finish(reply.lease(), success);
        if (reply.channelLease() != null) cooldown.finish(reply.channelLease(), success);
    }

    public FaqMatcher.Decision lookup(String input, String discordChannel) {
        var state = repository.snapshot();
        if (input == null || input.isBlank() || input.length() > 512) return new FaqMatcher.Decision(null, null, false);
        String query = input.strip().toLowerCase(Locale.ROOT);
        String command = query.startsWith("/f ") ? "/r " + query.substring(3) : query;
        String id = COMMANDS.getOrDefault(command, query.replace(' ', '_'));
        for (var entry : state.entries()) {
            if (entry.getId().equals(id)) return exact(entry, discordChannel);
        }
        for (var entry : state.entries()) {
            if (entry.getTitle().equalsIgnoreCase(query)) return exact(entry, discordChannel);
        }
        return state.matcher().rank(FaqNormalizer.normalize(input), state.config().getConfidenceThreshold(), discordChannel);
    }

    private static FaqMatcher.Decision exact(FaqEntry entry, String channel) {
        return new FaqMatcher.Decision(FaqMatcher.visible(entry, channel)
                ? new FaqMatcher.MatchResult(entry, 100) : null, null, false);
    }

    public List<FaqEntry> suggestions(String query, String channel) {
        String text = FaqNormalizer.normalize(query);
        return repository.getEntries().stream().filter(e -> FaqMatcher.visible(e, channel))
                .filter(e -> text.isBlank() || e.getId().startsWith(query.toLowerCase(Locale.ROOT))
                        || FaqNormalizer.normalize(e.getTitle()).contains(text))
                .limit(25).toList();
    }

    public List<FaqEntry> getEntries() { return repository.getEntries(); }
    public FaqConfig getConfig() { return repository.getConfig(); }
}
