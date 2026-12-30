package fr.cantale.plugin.discord.listeners;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.components.buttons.Button;

import java.awt.Color;
import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Envoie le message de bienvenue stylisé dans le salon général.
 * Déclenché UNIQUEMENT après vérification réussie (appelé par VerificationListener),
 * plus jamais au simple join.
 */
public class WelcomeListener extends ListenerAdapter {

    // Salon général (chat public)
    private static final long WELCOME_CHANNEL_ID = 1504899974775967894L;

    // Phrases d'intro qui tournent aléatoirement pour éviter la répétition
    private static final String[] INTROS = {
        "Un nouveau nom vient de s'inscrire sur les terres de Cantale.",
        "Les bannières se lèvent : un joueur de plus rejoint les royaumes.",
        "La porte de Cantale s'ouvre. Construis, farme, et trouve ton royaume.",
        "Un nouveau venu foule le sol de Cantale. Le Hub t'attend.",
        "Cantale accueille un nouveau visage. Quatre mondes, un seul départ."
    };

    /**
     * À appeler après qu'un membre ait validé la vérification.
     */
    public void sendWelcome(Guild guild, Member member) {
        TextChannel channel = guild.getTextChannelById(WELCOME_CHANNEL_ID);
        if (channel == null) return;

        String intro = INTROS[ThreadLocalRandom.current().nextInt(INTROS.length)];
        int memberCount = guild.getMemberCount();

        EmbedBuilder embed = new EmbedBuilder()
            .setColor(new Color(0x1A1A1A))
            .setAuthor("CANTALE — NOUVELLE ARRIVÉE", "https://www.cantale.world")
            .setTitle("⬡ ⬡ ⬡  " + member.getEffectiveName() + " a rejoint Cantale")
            .setDescription(
                intro + "\n\n" +
                member.getAsMention() + ", bienvenue en **Saison 1**. " +
                "Le respawn est libre. Forme un royaume, construis, farme, et bats-toi en warzone.\n\n" +
                "Java et Bedrock. IP `play.cantale.world`."
            )
            .addField("🌍 Explorer", "[cantale.world](https://www.cantale.world) · [Boutique](https://www.cantale.world/boutique)", true)
            .addField("👥 Population", "Tu es le membre n°" + memberCount, true)
            .setThumbnail(member.getEffectiveAvatarUrl())
            .setFooter("Cantale — L'effort crée les forts", null)
            .setTimestamp(Instant.now());

        channel.sendMessageEmbeds(embed.build())
            .addActionRow(
                Button.link("https://www.cantale.world", "🌐 Le site"),
                Button.link("https://www.cantale.world/boutique", "🛒 La boutique")
            )
            .queue();
    }
}
