package fr.cantale.plugin.discord.listeners;

import fr.cantale.plugin.discord.host.DiscordHost;
import fr.cantale.plugin.chatbot.faq.FaqCore;
import fr.cantale.plugin.discord.DiscordChannels;
import fr.cantale.plugin.discord.DiscordConfig;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.time.Instant;
import java.util.Set;

/**
 * Adaptateur Discord du bot FAQ.
 * Écoute les messages textuels et répond par embed.
 */
public class FaqDiscordListener {

    private final DiscordHost plugin;
    private final FaqCore faqCore;
    private final DiscordConfig discordConfig;

    public FaqDiscordListener(DiscordHost plugin, FaqCore faqCore, DiscordConfig discordConfig) {
        this.plugin = plugin;
        this.faqCore = faqCore;
        this.discordConfig = discordConfig;
    }

    public boolean accepts(long id) {
        var channels = faqCore.getConfig().getDiscordChannels();
        long configured = discordConfig.getFaqChannelId();
        return id > 0 && (channels.contains(id) || id == configured
                || (channels.isEmpty() && configured <= 0 && id == discordConfig.getSupportChannelId()));
    }

    public void answerApproved(@NotNull MessageReceivedEvent event) {
        if (!(event.getChannel() instanceof TextChannel channel) || !accepts(channel.getIdLong())
                || !DiscordChannels.eligible(channel, discordConfig) || !channel.canTalk()) return;
        var reply = faqCore.automatic(event.getMessage().getContentRaw(), event.getAuthor().getId(), channel.getId());
        if (reply == null) return;
        try {
            if (!faqCore.current(reply) || !accepts(channel.getIdLong())) {
                faqCore.finish(reply, false);
                return;
            }
            var embed = new EmbedBuilder().setColor(new Color(0x1A1A1A))
                    .setTitle(reply.entry().getTitle()).setDescription(reply.entry().getResponse())
                    .setFooter("Besoin de précisions ? Utilise /faq en privé.").setTimestamp(Instant.now()).build();
            event.getMessage().replyEmbeds(embed).mentionRepliedUser(false).setAllowedMentions(Set.of())
                    .queue(ok -> faqCore.finish(reply, true), error -> {
                        faqCore.finish(reply, false);
                        plugin.getLogger().warning("[Discord FAQ] Réponse non remise.");
                    });
        } catch (RuntimeException error) {
            faqCore.finish(reply, false);
            throw error;
        }
    }
}
