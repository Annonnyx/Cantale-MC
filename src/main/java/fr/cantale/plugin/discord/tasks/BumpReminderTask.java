package fr.cantale.plugin.discord.tasks;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.time.Instant;

/**
 * Rappel automatique pour bump le serveur sur Disboard, toutes les 2h01.
 *
 * IMPORTANT : ce bot ne peut pas exécuter lui-même la commande /bump à la place
 * d'un membre. Discord considère qu'un bot qui déclenche automatiquement des
 * interactions/slash commands à la place d'un humain relève de l'automatisation
 * de compte (proche du "self-bot"), ce qui est interdit par les CGU développeurs
 * de Discord et peut entraîner un bannissement du bot, voire des sanctions sur
 * Disboard. La commande /bump doit donc toujours être cliquée par un vrai membre.
 *
 * Ce que fait cette tâche : elle poste un rappel dans le salon toutes les
 * 2h01min (le cooldown Disboard est de 2h, +1min de marge de sécurité) pour
 * qu'un membre clique lui-même sur /bump.
 */
public class BumpReminderTask implements Runnable {

    public static final long BUMP_CHANNEL_ID = 1271524199231656112L;

    // 2h01min en ticks Minecraft (20 ticks = 1 seconde)
    public static final long PERIOD_TICKS = (2 * 60 * 60 + 60) * 20L; // 7260s * 20

    private final fr.cantale.plugin.discord.host.DiscordHost plugin;
    private final JDA jda;

    public BumpReminderTask(fr.cantale.plugin.discord.host.DiscordHost plugin, JDA jda) {
        this.plugin = plugin;
        this.jda = jda;
    }

    /** À appeler une fois au démarrage du plugin pour lancer le cycle de rappels. */
    public void start() {
        // Register a lightweight listener to detect an actual bump message from Disboard (or similar)
        // When a bump is detected we reschedule the next reminder to PERIOD_TICKS after that event.
        jda.addEventListener(new ListenerAdapter() {
            @Override
            public void onMessageReceived(@NotNull MessageReceivedEvent event) {
                if (!event.isFromGuild() || event.getGuild().getIdLong() != plugin.getDiscordBot().getConfig().getGuildId()
                        || !event.getAuthor().isBot() || event.getChannel().getIdLong() != BUMP_CHANNEL_ID) return;
                if (jda.getSelfUser() != null && event.getAuthor().getIdLong() == jda.getSelfUser().getIdLong()) return;

                if (event.getAuthor().getIdLong()!=302050872383242240L) return; // Disboard
                boolean looksLikeBump = confirmed(event.getMessage().getContentRaw())
                        || event.getMessage().getEmbeds().stream().anyMatch(e -> confirmed(e.getTitle()) || confirmed(e.getDescription()));
                if (looksLikeBump) {
                    // Reschedule next reminder relative to now
                    long until=System.currentTimeMillis()+PERIOD_TICKS*50L;
                    plugin.getDiscordBot().store().write("bump",db -> {
                        String key = "bump/" + BUMP_CHANNEL_ID;
                        fr.cantale.plugin.discord.BotStore.reserve(db,key,event.getMessageId(),System.currentTimeMillis(),PERIOD_TICKS*50L);
                        return fr.cantale.plugin.discord.BotStore.update(db,
                                "UPDATE bot_state SET lease_until=? WHERE state_key=? AND lease_until<?",until,key,until);
                    });
                }
            }
        });

        plugin.runTimerAsync(this,1200,1200);
    }

    static boolean confirmed(String text) {
        if (text==null) return false;
        String lower=text.toLowerCase(java.util.Locale.ROOT);
        return lower.contains("bump done") || lower.contains("bump effectué") || lower.contains("serveur bumpé")
                || lower.contains("bumped the server") || lower.contains("bump réussi");
    }

    @Override public void run() {
        var controls = plugin.getDiscordBot().controls();
        TextChannel channel = jda.getTextChannelById(BUMP_CHANNEL_ID);
        if (channel == null || !channel.canTalk() || channel.getGuild().getIdLong() != plugin.getDiscordBot().getConfig().getGuildId()) return;
        String key = "bump/" + BUMP_CHANNEL_ID;
        try (var db = plugin.getDatabaseManager().getConnection()) {
            if (db==null || !controls.refresh(db).on("bump")) return;
            boolean first = fr.cantale.plugin.discord.BotStore.read(db,key) == null;
            if (!fr.cantale.plugin.discord.BotStore.reserve(db,key,java.util.UUID.randomUUID().toString(),
                    System.currentTimeMillis(),PERIOD_TICKS*50L) || first) return;
        } catch (java.sql.SQLException error) {
            plugin.getLogger().warning("[Discord] Rappel bump suspendu.");
            return;
        }

        EmbedBuilder embed = new EmbedBuilder()
            .setColor(new Color(0x1A1A1A))
            .setTitle("⬡ C'est l'heure du bump !")
            .setDescription("Le cooldown Disboard est terminé.\n" +
                "Tape **/bump** ici pour faire remonter Cantale dans le classement du serveur.")
            .setFooter("Rappel automatique — prochain dans environ 2h01", null)
            .setTimestamp(Instant.now());

        if (!controls.state().on("bump")) return;
        var request = channel.sendMessageEmbeds(embed.build());
        if (controls.state().on("here")) request.setContent("@here");
        request.queue(ok -> {},
                error -> plugin.getLogger().warning("[Discord] Rappel bump refusé."));
    }
}
