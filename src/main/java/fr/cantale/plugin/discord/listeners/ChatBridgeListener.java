package fr.cantale.plugin.discord.listeners;

import fr.cantale.plugin.discord.DiscordConfig;
import fr.cantale.plugin.discord.host.DiscordHost;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Pont chat Minecraft ↔ Discord.
 * Envoi MC → Discord (via events Bukkit).
 * Réception Discord → MC (via events JDA).
 */
public class ChatBridgeListener {

    private final DiscordHost plugin;
    private final DiscordConfig config;
    private final JDA jda;

    public ChatBridgeListener(DiscordHost plugin, DiscordConfig config, JDA jda) {
        this.plugin = plugin;
        this.config = config;
        this.jda = jda;
    }

    /**
     * Appelé par ChatListener quand un joueur parle dans MC.
     */
    public void sendToDiscord(String playerName, String message) {
        if (!config.isChatBridgeEnabled() || !plugin.getDiscordBot().controls().state().on("chat") || jda == null) return;

        var channel = jda.getTextChannelById(config.getMcChatChannelId());
        if (!fr.cantale.plugin.discord.DiscordChannels.eligible(channel, config)) return;
        String format = config.getMcToDiscordFormat()
                .replace("%player%", stripMinecraftColors(playerName))
                .replace("%message%", stripMinecraftColors(message))
                .replace("%server%", "Cantale");
        channel.sendMessage(format).setAllowedMentions(java.util.Set.of()).queue(null,
                error -> plugin.getLogger().warning("[Discord] Relais du chat refusé."));
    }

    /**
     * Messages système (join, quit, death) → Discord.
     */
    public void sendSystemToDiscord(String formattedMessage) {
        if (!config.isChatBridgeEnabled() || !plugin.getDiscordBot().controls().state().on("chat") || jda == null) return;

        GuildMessageChannel channel = jda.getChannelById(GuildMessageChannel.class, config.getMcChatChannelId());
        if (channel == null) return;

        EmbedBuilder embed = new EmbedBuilder()
            .setColor(Color.GRAY)
            .setDescription("*" + stripMinecraftColors(formattedMessage) + "*")
            .setTimestamp(Instant.now());

        channel.sendMessageEmbeds(embed.build()).queue();
    }

    private String stripMinecraftColors(String input) {
        if (input == null) return null;
        return input.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
    }

    /**
     * Envoi serveur status → Discord (player count, TPS).
     */
    public void sendServerStatus(int online, int max, double tps) {
        if (jda == null) return;

        GuildMessageChannel channel = jda.getChannelById(GuildMessageChannel.class, config.getMinecraftStatusChannelId());
        if (channel == null) return;

        String status = tps > 18 ? "🟢" : tps > 15 ? "🟡" : "🔴";
        String msg = status + " **Cantale** — " + online + "/" + max + " joueurs — TPS: " + String.format("%.1f", tps);

        // On envoie un message simple (le salon peut avoir un message pin édité)
        // Pour un vrai statut persistant il faudrait éditer un message existant
        channel.sendMessage(msg).queue(
            sent -> sent.delete().queueAfter(30, TimeUnit.MINUTES)
        );
    }

    // ─── Discord → MC ───

    public void relayApproved(@NotNull MessageReceivedEvent event, boolean archive) {
        if (!config.isChatBridgeEnabled() || event.getChannel().getIdLong() != config.getMcChatChannelId()) return;

        String name = event.getMember() != null ? event.getMember().getEffectiveName() : event.getAuthor().getName();
        String message = event.getMessage().getContentRaw();

        // Filtres
        if (message.contains("@everyone") || message.contains("@here")) return;

        // Format
        String format = config.getDiscordToMcFormat()
            .replace("%name%", name)
            .replace("%message%", message);

        // Envoyer sur le serveur Minecraft + fil public du site
        plugin.runSync(() -> {
            plugin.broadcastMinecraft(format);
        });
        if (archive) plugin.archiveChat(name, message);
    }
}
