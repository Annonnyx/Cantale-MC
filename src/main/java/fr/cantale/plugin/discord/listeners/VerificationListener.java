package fr.cantale.plugin.discord.listeners;

import fr.cantale.plugin.discord.DiscordConfig;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import fr.cantale.plugin.discord.host.DiscordHost;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Gère la vérification des nouveaux membres et l'attribution des rôles.
 * Le message de bienvenue public n'est envoyé qu'APRÈS vérification réussie
 * (voir onButtonInteraction), plus jamais au simple join.
 */
public class VerificationListener extends ListenerAdapter {

    final fr.cantale.plugin.discord.DiscordPanels panels;
    private final DiscordHost plugin;
    private final DiscordConfig config;
    private final WelcomeListener welcomeListener;
    private final Map<Long, Long> cooldowns = new ConcurrentHashMap<>();

    public VerificationListener(DiscordHost plugin, DiscordConfig config, WelcomeListener welcomeListener,
                                fr.cantale.plugin.discord.DiscordPanels panels) {
        this.panels = panels;
        this.plugin = plugin;
        this.config = config;
        this.welcomeListener = welcomeListener;
    }

    @Override
    public void onGuildMemberJoin(@NotNull GuildMemberJoinEvent event) {
        Guild guild = event.getGuild();
        if (guild.getIdLong() != config.getGuildId()) return;
        Member member = event.getMember();

        // Attribuer rôle non-vérifié — aucun message public tant que le membre n'est pas vérifié
        Role unverified = guild.getRoleById(config.getUnverifiedRoleId());
        if (unverified != null) {
            guild.addRoleToMember(member, unverified).queue();
        }

        // Ping de bienvenue dans le salon de vérification, auto-supprimé après 60s
        // pour ne pas encombrer le salon pendant les vagues d'arrivées.
        TextChannel verificationChannel = guild.getTextChannelById(config.getVerificationChannelId());
        if (verificationChannel != null) {
            verificationChannel.sendMessage("👋 " + member.getAsMention() +
                    " Bienvenue ! Clique sur le bouton **Se vérifier** ci-dessous pour accéder au serveur.")
                .queue(msg -> msg.delete().queueAfter(60, TimeUnit.SECONDS));
        }

        // Log immédiat de l'arrivée du membre (non-vérifié) dans le salon de mod-logs
        TextChannel modLogs = guild.getTextChannelById(config.getModLogsChannelId());
        if (modLogs != null) {
            EmbedBuilder embed = new EmbedBuilder()
                .setColor(Color.ORANGE)
                .setTitle("📥 Nouveau membre rejoint (Non vérifié)")
                .addField("Membre", member.getAsMention() + " (`" + member.getUser().getAsTag() + "`)", true)
                .addField("ID", "`" + member.getId() + "`", true)
                .addField("Création du compte", "<t:" + member.getUser().getTimeCreated().toEpochSecond() + ":R>", false)
                .setThumbnail(member.getEffectiveAvatarUrl())
                .setTimestamp(Instant.now());

            modLogs.sendMessageEmbeds(embed.build()).queue();
        }
    }

    /** Envoie le panel de vérification permanent dans #verification (appelé au startup). */
    public void sendVerificationPanel(Guild guild) {
        TextChannel verification = guild.getTextChannelById(config.getVerificationChannelId());
        if (verification == null) return;

        EmbedBuilder embed = new EmbedBuilder()
            .setColor(Color.CYAN)
            .setTitle("🔐 Vérification obligatoire")
            .setDescription("Pour accéder au serveur Cantale, clique sur le bouton **Se vérifier** ci-dessous.\n\n" +
                "📜 Pense à lire les règles dans <#" + config.getRulesChannelId() + ">.")
            .setFooter("Cantale — Saison 1", null)
            .setTimestamp(Instant.now());

        panels.publish(verification, embed.build(), Button.success("verify_button", "✅ Se vérifier"), ok -> {
            if (!ok) plugin.getLogger().warning("[Discord] Panneau de vérification indisponible.");
        });
    }

    /** Envoie le panel "Accepter le règlement" dans le salon règles. */
    public void sendRulesPanel(Guild guild, java.util.function.Consumer<Boolean> result) {
        TextChannel rules = guild.getTextChannelById(config.getRulesChannelId());
        if (rules == null) { result.accept(false); return; }

        EmbedBuilder embed = new EmbedBuilder()
            .setColor(Color.ORANGE)
            .setTitle("📜 Acceptation du règlement")
            .setDescription("Merci de lire attentivement le règlement de ce salon.\n\n" +
                "Quand c'est fait, clique sur le bouton **Accepter le règlement** ci-dessous pour confirmer ta lecture.")
            .setFooter("Cantale — Saison 1", null)
            .setTimestamp(Instant.now());

        panels.publish(rules, embed.build(), Button.primary("accept_rules", "📜 Accepter le règlement"), result);
    }

    @Override
    public void onButtonInteraction(@NotNull ButtonInteractionEvent event) {
        if (event.getGuild() == null || event.getGuild().getIdLong() != config.getGuildId()) return;
        switch (event.getComponentId()) {
            case "verify_button" -> handleVerifyButton(event);
            case "accept_rules" -> handleAcceptRules(event);
            default -> {}
        }
    }

    private void handleVerifyButton(@NotNull ButtonInteractionEvent event) {
        if (event.getGuild() == null) return;

        Member member = event.getMember();
        if (member == null) return;

        Guild guild = event.getGuild();

        // Vérifier si déjà vérifié
        Role verified = guild.getRoleById(config.getVerifiedRoleId());
        if (verified != null && member.getRoles().contains(verified)) {
            event.reply("✅ Tu es déjà vérifié !").setEphemeral(true).queue();
            return;
        }

        Role unverified = guild.getRoleById(config.getUnverifiedRoleId());
        var self = guild.getSelfMember();
        boolean remove = unverified != null && member.getRoles().contains(unverified);
        if (verified == null || !self.hasPermission(net.dv8tion.jda.api.Permission.MANAGE_ROLES)
                || !self.canInteract(verified) || (remove && !self.canInteract(unverified))) {
            event.reply("Rôle inaccessible. Contacte le staff.").setEphemeral(true).queue();
            return;
        }
        long now = System.currentTimeMillis();
        cooldowns.values().removeIf(until -> until <= now);
        long id = member.getIdLong();
        if (cooldowns.putIfAbsent(id, now + 30_000) != null) {
            event.reply("Vérification en cours.").setEphemeral(true).queue();
            return;
        }
        event.deferReply(true).queue(hook -> {
            try {
                guild.modifyMemberRoles(member, java.util.List.of(verified),
                        remove ? java.util.List.of(unverified) : java.util.List.of()).queue(ok -> {
                    cooldowns.put(id, System.currentTimeMillis() + 5000);
                    hook.editOriginal("Tu es vérifié ! Bienvenue sur Cantale.").queue();
                    member.getUser().openPrivateChannel()
                            .flatMap(ch -> ch.sendMessage("Vérification réussie !\n" + config.getWelcomeMessage()))
                            .queue(null, failure -> plugin.getLogger().fine("[Discord] MP de bienvenue refusé."));
                    welcomeListener.sendWelcome(guild, member);
                    logVerification(guild, member, true);
                }, failure -> {
                    cooldowns.remove(id);
                    hook.editOriginal("Attribution du rôle impossible. Contacte le staff.").queue();
                });
            } catch (RuntimeException error) {
                cooldowns.remove(id);
                hook.editOriginal("Vérification indisponible. Contacte le staff.").queue();
            }
        }, failure -> cooldowns.remove(id));
    }

    private void handleAcceptRules(@NotNull ButtonInteractionEvent event) {
        if (event.getGuild() == null) return;

        Member member = event.getMember();
        if (member == null) return;

        Guild guild = event.getGuild();

        // Seuls les membres déjà vérifiés peuvent accepter le règlement
        Role verified = guild.getRoleById(config.getVerifiedRoleId());
        if (verified == null || !member.getRoles().contains(verified)) {
            event.reply("❌ Tu dois d'abord te vérifier dans <#" + config.getVerificationChannelId() +
                    "> avant d'accepter le règlement.")
                .setEphemeral(true).queue();
            return;
        }

        event.reply("✅ Tu as accepté le règlement.").setEphemeral(true).queue();
        logRulesAccept(guild, member);
    }

    private void logRulesAccept(Guild guild, Member member) {
        TextChannel logs = guild.getTextChannelById(config.getModLogsChannelId());
        if (logs == null) return;

        EmbedBuilder embed = new EmbedBuilder()
            .setColor(Color.BLUE)
            .setTitle("📜 Règlement accepté")
            .addField("Utilisateur", member.getAsMention() + " (`" + member.getId() + "`)", false)
            .setTimestamp(Instant.now());

        logs.sendMessageEmbeds(embed.build()).queue();
    }

    @Override
    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        if (event.getMember() == null) return;

        long channelId = event.getChannel().getIdLong();

        // Vérification via réaction (si configuré)
        if (config.getVerificationMethod().equals("reaction") && channelId == config.getVerificationChannelId()) {
            // Méthode non implémentée ici, le bouton est plus fiable
        }

        // Rappel auto dans salon vérification
        if (channelId == config.getVerificationChannelId()) {
            Member member = event.getMember();
            if (member != null) {
                Role verified = event.getGuild().getRoleById(config.getVerifiedRoleId());
                if (verified != null && !member.getRoles().contains(verified)) {
                    event.getMessage().reply("Pour accéder au serveur, clique sur le bouton **Se vérifier** dans <#" + config.getVerificationChannelId() + ">.").queue(
                        msg -> msg.delete().queueAfter(30, TimeUnit.SECONDS)
                    );
                }
            }
        }
    }

    private void logVerification(Guild guild, Member member, boolean success) {
        TextChannel logs = guild.getTextChannelById(config.getModLogsChannelId());
        if (logs == null) return;

        EmbedBuilder embed = new EmbedBuilder()
            .setColor(success ? Color.GREEN : Color.RED)
            .setTitle(success ? "✅ Vérification réussie" : "❌ Vérification échouée")
            .addField("Utilisateur", member.getAsMention() + " (`" + member.getId() + "`)", false)
            .setTimestamp(Instant.now());

        logs.sendMessageEmbeds(embed.build()).queue();
    }
}
