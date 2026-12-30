package fr.cantale.plugin.discord.listeners;

import fr.cantale.plugin.discord.host.DiscordHost;
import fr.cantale.plugin.discord.DiscordConfig;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Salon compteur Discord — règles strictes :
 * <ul>
 *   <li>Message = exactement l'entier suivant (espaces optionnels uniquement)</li>
 *   <li>Pas de lettres, préfixes, suffixes (« r », « 12r », « n12 »…)</li>
 *   <li>Doit être {@code previous + 1}</li>
 *   <li>Un même auteur ne peut pas compter deux fois de suite</li>
 * </ul>
 * Tout message invalide est supprimé (Manage Messages) + avertissement FR court.
 */
public class CountingListener extends ListenerAdapter {

    /** Entier positif seul, espaces optionnels autour — rien d'autre. */
    private static final Pattern STRICT_INTEGER = Pattern.compile("^\\s*(\\d+)\\s*$");
    private static final String STATE_FILE = "discord-counting.yml";
    private static final int HISTORY_SCAN = 100;
    private static final Emoji WRONG_REACT = Emoji.fromUnicode("❌");

    private final DiscordHost plugin;
    private final DiscordConfig config;
    private final AtomicLong current = new AtomicLong(0L);
    private final AtomicLong lastAuthorId = new AtomicLong(0L);
    private final java.util.Queue<MessageReceivedEvent> waiting = new java.util.ArrayDeque<>();
    private boolean running;
    private volatile boolean hydrated;

    public CountingListener(DiscordHost plugin, DiscordConfig config) {
        this.plugin = plugin;
        this.config = config;
        loadFromFile();
    }

    /**
     * Synchronise le compteur avec l'historique du salon (à appeler après JDA ready).
     * Priorité à la base partagée, puis au fichier historique et enfin au salon.
     */
    public void hydrateFromHistory(JDA jda) {
        if (hydrated) return;
        String key = "count/" + config.getCountingChannelId();
        plugin.getDiscordBot().store().submit("reprise compteur",db -> fr.cantale.plugin.discord.BotStore.read(db,key),
                state -> {
                    if (state == null) { bootstrap(jda); return; }
                    String[] parts = state.split("/");
                    current.set(Long.parseLong(parts[0]));
                    lastAuthorId.set(Long.parseLong(parts[1]));
                    ready();
                }, () -> plugin.getLogger().warning("[Discord] Compteur suspendu en attente de la base."));
    }

    private void bootstrap(JDA jda) {
        long channelId = config.getCountingChannelId();
        if (channelId <= 0L || jda == null) {
            ready();
            return;
        }

        TextChannel channel = jda.getTextChannelById(channelId);
        if (channel == null) {
            plugin.getLogger().info("[Discord Counting] Salon introuvable (id=" + channelId
                + "), compteur fichier=" + current.get());
            ready();
            return;
        }

        channel.getHistory().retrievePast(HISTORY_SCAN).queue(messages -> {
            HistoryHit hit = findLastValidCountInHistory(messages);
            long fileValue = current.get();
            if (fileValue > 0L) {
                plugin.getLogger().info("[Discord Counting] Compteur fichier conservé : " + fileValue
                    + (hit != null ? " (historique récent ≈ " + hit.number + ")" : ""));
            } else if (hit != null) {
                current.set(hit.number);
                lastAuthorId.set(hit.authorId);
                plugin.getLogger().info("[Discord Counting] Compteur repris depuis l'historique : " + hit.number);
            } else {
                plugin.getLogger().info("[Discord Counting] Aucun compte trouvé — départ à 0.");
            }
            plugin.getLogger().info("[Discord Counting] Actif sur #" + channel.getName()
                + " — prochain attendu : " + (current.get() + 1)
                + " (strict, anti double-post)");
            ready();
        }, err -> {
            plugin.getLogger().warning("[Discord Counting] Historique illisible : " + err.getMessage()
                + " — compteur fichier=" + current.get());
            ready();
        });
    }

    @Override
    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        if (!plugin.getDiscordBot().controls().state().on("count")) return;
        if (!event.isFromGuild()) return;
        if (event.getAuthor().isBot() || event.getMessage().isWebhookMessage()) return;

        long channelId = config.getCountingChannelId();
        if (channelId <= 0L || event.getChannel().getIdLong() != channelId) return;

        if (event.getGuild().getIdLong() != config.getGuildId()) return;
        synchronized (waiting) {
            if (waiting.size() >= 256) {
                plugin.getLogger().warning("[Discord] File du compteur saturée.");
                return;
            }
            waiting.add(event);
        }
        drain();
    }

    private void ready() {
        hydrated = true;
        drain();
    }

    private void drain() {
        MessageReceivedEvent event;
        synchronized (waiting) {
            if (running || !hydrated || waiting.isEmpty()) return;
            running = true;
            event = waiting.remove();
        }
        plugin.getDiscordBot().store().submit("compteur", db -> fr.cantale.plugin.discord.CountingStore.advance(db,
                config.getCountingChannelId(),event.getMessageIdLong(),event.getAuthor().getIdLong(),
                extractCountNumber(event.getMessage().getContentRaw()),current.get(),lastAuthorId.get()), decision -> {
            if (decision != null) {
                current.set(decision.value());
                lastAuthorId.set(decision.author());
                long next = decision.value() + 1;
                switch (decision.outcome()) {
                    case "ok" -> event.getMessage().addReaction(Emoji.fromUnicode("✅")).queue(null, ignored -> {});
                    case "author" -> rejectWrong(event,next,"laisse quelqu’un d’autre compter.");
                    default -> rejectWrong(event,next,"envoie uniquement **" + next + "**.");
                }
            }
            complete();
        }, this::complete);
    }

    private void complete() {
        synchronized (waiting) { running = false; }
        drain();
    }

    private void rejectWrong(MessageReceivedEvent event, long expected, String reason) {
        Message message = event.getMessage();
        TextChannel channel = event.getChannel() instanceof TextChannel tc ? tc : null;

        boolean canManage = channel != null
            && event.getGuild().getSelfMember().hasPermission(channel, Permission.MESSAGE_MANAGE);

        Runnable warn = () -> {
            if (channel == null) return;
            String text = "❌ " + reason;
            channel.sendMessage(event.getAuthor().getAsMention() + " " + text)
                .queue(m -> m.delete().queueAfter(8, TimeUnit.SECONDS), ignored -> {});
        };

        if (canManage) {
            message.delete().reason("Compteur Discord : " + reason).queue(
                ok -> warn.run(),
                err -> {
                    message.addReaction(WRONG_REACT).queue(null, ignored -> {});
                    warn.run();
                }
            );
        } else {
            message.addReaction(WRONG_REACT).queue(null, ignored -> {});
            warn.run();
        }
    }

    /**
     * Accepte uniquement un message dont le contenu entier est un entier (espaces OK).
     * @return null si format invalide
     */
    static Long extractCountNumber(String content) {
        if (content == null) return null;
        Matcher m = STRICT_INTEGER.matcher(content);
        if (!m.matches()) return null;
        return parseLongSafe(m.group(1));
    }

    private static Long parseLongSafe(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private HistoryHit findLastValidCountInHistory(List<Message> messages) {
        // messages : du plus récent au plus ancien
        for (Message msg : messages) {
            if (msg.getAuthor().isBot() || msg.isWebhookMessage()) continue;
            Long n = extractCountNumber(msg.getContentRaw());
            if (n != null && n >= 0L) {
                return new HistoryHit(n, msg.getAuthor().getIdLong());
            }
        }
        return null;
    }

    private void loadFromFile() {
        File file = new File(plugin.getDataFolder(), STATE_FILE);
        if (!file.exists()) return;
        FileConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        long value = yaml.getLong("current", 0L);
        if (value < 0L) value = 0L;
        current.set(value);
        lastAuthorId.set(yaml.getLong("last-author-id", 0L));
        plugin.getLogger().info("[Discord Counting] Compteur chargé depuis fichier : " + value);
    }

    public long getCurrent() {
        return current.get();
    }

    private record HistoryHit(long number, long authorId) {}
}
