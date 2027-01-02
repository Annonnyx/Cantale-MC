package fr.cantale.plugin.discord.commands;

import fr.cantale.plugin.discord.host.DiscordHost;
import fr.cantale.plugin.util.PublicRankingExclusions;
import fr.cantale.plugin.chatbot.faq.FaqCore;
import fr.cantale.plugin.chatbot.faq.FaqEntry;
import fr.cantale.plugin.chatbot.faq.FaqMatcher;
import fr.cantale.plugin.discord.listeners.TicketListener;
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import fr.cantale.plugin.discord.DiscordConfig;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.text.TextInput;
import net.dv8tion.jda.api.interactions.components.text.TextInputStyle;
import net.dv8tion.jda.api.interactions.modals.Modal;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;


/**
 * Enregistre et gère les slash commands de modération.
 */
public class SlashCommandManager extends ListenerAdapter {

    private final DiscordHost plugin;
    private final DiscordConfig config;
    private final FaqCore faqCore;
    private final AccountCommands accounts;
    private final fr.cantale.plugin.discord.commands.GiveawayManager giveawayManager;
    private fr.cantale.plugin.discord.listeners.ModConfigPanelListener modConfigPanel;
    private fr.cantale.plugin.discord.listeners.VerificationListener verificationListener;

    public SlashCommandManager(DiscordHost plugin, DiscordConfig config, FaqCore faqCore) {
        this.plugin = plugin;
        this.config = config;
        this.faqCore = faqCore;
        this.accounts = new AccountCommands(plugin);
        this.giveawayManager = new fr.cantale.plugin.discord.commands.GiveawayManager(plugin);
    }

    public void setModConfigPanel(fr.cantale.plugin.discord.listeners.ModConfigPanelListener panel) {
        this.modConfigPanel = panel;
    }

    public void setVerificationListener(fr.cantale.plugin.discord.listeners.VerificationListener listener) {
        this.verificationListener = listener;
    }

    public void register(Guild guild) {
        var declared = commands();
        guild.retrieveCommands().queue(existing -> {
            plugin.getLogger().info("[Discord] " + existing.size() + " commandes présentes, "
                    + declared.size() + " commandes Cantale à synchroniser.");
            // Conserver les commandes de guilde qui ne sont pas déclarées par le plugin.
            var pending = new java.util.concurrent.atomic.AtomicInteger(declared.size());
            for (var data : declared) {
                guild.upsertCommand(data).queue(ok -> {
                    if (pending.decrementAndGet() == 0) guild.retrieveCommands().queue(actual -> {
                        var names = actual.stream().map(c -> c.getName()).collect(java.util.stream.Collectors.toSet());
                        var missing = declared.stream().map(c -> c.getName()).filter(n -> !names.contains(n)).toList();
                        if (missing.isEmpty()) plugin.getLogger().info("[Discord] " + declared.size() + " commandes vérifiées.");
                        else plugin.getLogger().warning("[Discord] Commandes absentes " + missing);
                    }, failure -> plugin.getLogger().warning("[Discord] Vérification du registre impossible."));
                }, error -> plugin.getLogger().warning("[Discord] Échec de synchronisation de /" + data.getName()));
            }
        }, error -> plugin.getLogger().warning("[Discord] Inventaire impossible. Commandes existantes conservées."));
    }

    static List<SlashCommandData> commands() {
        return List.of(
            TicketListener.command(),
            Commands.slash("help", "Aide Saison 1 : commandes Minecraft et Discord")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("aide", "Alias de /help — aide Saison 1")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("warn", "Avertir un membre")
                .addOption(OptionType.USER, "utilisateur", "Membre à avertir", true)
                .addOption(OptionType.STRING, "raison", "Raison de l'avertissement", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MODERATE_MEMBERS)),

            Commands.slash("mute", "Timeout un membre")
                .addOption(OptionType.USER, "utilisateur", "Membre à timeout", true)
                .addOption(OptionType.INTEGER, "durée", "Durée en minutes", true)
                .addOption(OptionType.STRING, "raison", "Raison", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MODERATE_MEMBERS)),

            Commands.slash("kick", "Expulser un membre")
                .addOption(OptionType.USER, "utilisateur", "Membre à expulser", true)
                .addOption(OptionType.STRING, "raison", "Raison", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.KICK_MEMBERS)),

            Commands.slash("ban", "Bannir un membre")
                .addOption(OptionType.USER, "utilisateur", "Membre à bannir", true)
                .addOption(OptionType.STRING, "raison", "Raison", true)
                .addOption(OptionType.INTEGER, "jours", "Jours de messages à supprimer (0-7)", false)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.BAN_MEMBERS)),

            Commands.slash("clear", "Supprimer des messages")
                .addOption(OptionType.INTEGER, "nombre", "Nombre de messages (1-100)", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MESSAGE_MANAGE)),

            Commands.slash("quiz", "Teste tes connaissances de Minecraft et de Cantale"),
            Commands.slash("paris", "Voir les paris en Cantox et leurs résultats, mises en jeu uniquement")
                .addOption(OptionType.STRING, "id", "Identifiant du pari", false),
            Commands.slash("defis", "Objectif et classement des défis de royaume en jeu"),
            Commands.slash("modstats", "Tableau de bord privé de la modération et des tickets")
                .addOptions(new OptionData(OptionType.INTEGER, "jours", "Période de 1 à 30 jours, 7 par défaut").setRequiredRange(1, 30))
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MODERATE_MEMBERS)),
            Commands.slash("infractions", "Voir les sanctions d'un membre")
                .addOption(OptionType.USER, "utilisateur", "Membre à inspecter", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MODERATE_MEMBERS)),

            Commands.slash("stats", "Stats du serveur Minecraft")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("status", "Statut en temps réel du serveur Minecraft")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("profile", "Stats d'un joueur Minecraft")
                .addOption(OptionType.STRING, "pseudo", "Pseudo du joueur", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("balance", "Afficher son solde Cantox (compte lié requis)")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("bal", "Alias de /balance")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("leaderboard", "Classement des joueurs")
                .addOptions(new OptionData(OptionType.STRING, "categorie", "Catégorie du classement", true)
                    .addChoice("Argent", "argent")
                    .addChoice("Kills", "kills")
                    .addChoice("Temps de jeu", "playtime")
                    .addChoice("Réactions chat", "chat_reactions"))
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("classement", "Alias de /leaderboard")
                .addOptions(new OptionData(OptionType.STRING, "categorie", "Catégorie du classement", true)
                    .addChoice("Argent", "argent")
                    .addChoice("Kills", "kills")
                    .addChoice("Temps de jeu", "playtime")
                    .addChoice("Réactions chat", "chat_reactions"))
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("fleaderboard", "Classement des royaumes")
                .addOptions(new OptionData(OptionType.STRING, "categorie", "Catégorie du classement", true)
                    .addChoice("PvP", "pvp")
                    .addChoice("Build", "build")
                    .addChoice("Économie", "eco")
                    .addChoice("Events", "events")
                    .addChoice("Argent", "argent"))
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("fclassement", "Alias de /fleaderboard — classement des royaumes")
                .addOptions(new OptionData(OptionType.STRING, "categorie", "Catégorie du classement", true)
                    .addChoice("PvP", "pvp")
                    .addChoice("Build", "build")
                    .addChoice("Économie", "eco")
                    .addChoice("Events", "events")
                    .addChoice("Argent", "argent"))
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("giveaway", "Lancer un giveaway Discord → récompenses Minecraft")
                .addOption(OptionType.STRING, "temps", "Durée (ex: 10m, 1h, 2h30m)", true)
                .addOption(OptionType.INTEGER, "gagnants", "Nombre de gagnants", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MODERATE_MEMBERS)),

            Commands.slash("link", "Lier son compte Minecraft")
                .addOption(OptionType.STRING, "code", "Code à 6 caractères généré en jeu avec /link", true)
                .addOption(OptionType.STRING, "pseudo", "Ton pseudo Minecraft exact (avec les majuscules)", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("linkforce", "[Admin] Forcer la liaison Discord ↔ Minecraft")
                .addOption(OptionType.STRING, "pseudo", "Pseudo Minecraft", true)
                .addOption(OptionType.STRING, "discord_id", "ID Discord (snowflake)", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.ADMINISTRATOR)),

            Commands.slash("unlink", "Délier son compte Minecraft")
                .addOption(OptionType.BOOLEAN, "confirmer", "Mets « Vrai » pour confirmer la suppression", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("forceunlink", "[Admin] Forcer la suppression de la liaison Discord d'un joueur")
                .addOption(OptionType.STRING, "pseudo", "Pseudo Minecraft à délier", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.ADMINISTRATOR)),

            Commands.slash("pay", "Payer un joueur Minecraft en Cantox")
                .addOption(OptionType.STRING, "joueur", "Pseudo du joueur", true)
                .addOption(OptionType.NUMBER, "montant", "Montant en Cantox", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("givevie", "Retiré en Saison 1 — respawn libre")
                .addOption(OptionType.STRING, "joueur", "Pseudo du joueur", true)
                .addOption(OptionType.INTEGER, "nombre", "Inactif en Saison 1", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("daily", "Récupérer sa récompense quotidienne Cantox (lien MC requis)")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("journalier", "Récupérer sa récompense quotidienne Cantox (lien MC requis)")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("annonce", "Poster une annonce générale sur le serveur")
                .addOption(OptionType.STRING, "message", "Contenu de l'annonce", true)
                .addOption(OptionType.CHANNEL, "salon", "Salon cible (défaut: annonces)", false)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MANAGE_CHANNEL)),

            Commands.slash("partenariat", "Gérer un partenariat (annonce + forum + rôle)")
                .addOption(OptionType.STRING, "message", "Contenu du partenariat", true)
                .addOption(OptionType.STRING, "titre", "Titre du post forum", true)
                .addOption(OptionType.USER, "membre", "Membre à promouvoir (optionnel)", false)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MANAGE_CHANNEL)),

            Commands.slash("miseajour", "Poster une mise à jour du serveur")
                .addOption(OptionType.STRING, "message", "Contenu de la mise à jour", true)
                .addOption(OptionType.CHANNEL, "salon", "Salon cible (défaut: annonces)", false)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MANAGE_CHANNEL)),

            Commands.slash("tournoi", "Annoncer un tournoi sur le serveur")
                .addOption(OptionType.STRING, "message", "Description du tournoi", true)
                .addOption(OptionType.CHANNEL, "salon", "Salon cible (défaut: annonces)", false)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MANAGE_CHANNEL)),

            Commands.slash("event", "Annoncer un événement sur le serveur")
                .addOption(OptionType.STRING, "message", "Description de l'événement", true)
                .addOption(OptionType.CHANNEL, "salon", "Salon cible (défaut: annonces)", false)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MANAGE_CHANNEL)),

            Commands.slash("bot-etat", "Vérifier la passerelle, les filtres et les annonces en attente")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.ADMINISTRATOR)),

            Commands.slash("rappel-bump", "Voir ou modifier le rappel Disboard")
                .addOption(OptionType.BOOLEAN, "actif", "Oui pour activer, non pour suspendre", false)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.ADMINISTRATOR)),

            Commands.slash("modconfig", "Ouvrir le panel de configuration de la modération Discord")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MODERATE_MEMBERS)),

            Commands.slash("rules", "Gérer le panel d'acceptation du règlement")
                .addSubcommands(new SubcommandData("setup", "Poster le panel d'acceptation dans le salon règles"))
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MANAGE_CHANNEL)),

            Commands.slash("msg", "Envoyer un message en jeu à un joueur Minecraft")
                .addOption(OptionType.STRING, "joueur", "Pseudo du joueur Minecraft", true)
                .addOption(OptionType.STRING, "message", "Message à envoyer", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.USE_APPLICATION_COMMANDS)),

            Commands.slash("say", "[Owner] Faire parler le bot")
                .addOption(OptionType.STRING, "message", "Message à envoyer", true)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.ADMINISTRATOR)),

            Commands.slash("off", "[Owner] Annonce le shutdown et arrête le serveur")
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.ADMINISTRATOR)),

            Commands.slash("faq", "Consulter la FAQ en privé")
                .addOptions(new OptionData(OptionType.STRING, "question", "Question ou sujet", true)
                        .setMaxLength(512).setAutoComplete(true)),

            Commands.slash("faq-admin", "Gérer la FAQ du bot")
                .addOptions(new OptionData(OptionType.STRING, "action", "Action à effectuer", true)
                    .addChoice("Recharger", "reload")
                    .addChoice("Aperçu", "preview")
                    .addChoice("Publier", "add")
                    .addChoice("Désactiver", "remove"))
                .addOption(OptionType.STRING, "id", "Identifiant de l'entrée FAQ", false)
                .addOption(OptionType.STRING, "triggers", "Triggers séparés par des virgules (pour add)", false)
                .addOption(OptionType.STRING, "response", "Réponse (pour add)", false)
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.MODERATE_MEMBERS))
        );
    }

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        if (event.getGuild() == null || event.getGuild().getIdLong() != config.getGuildId()) return;

        Member member = event.getMember();
        if (member == null) return;

        Permission needed = switch (event.getName()) {
            case "warn", "mute", "infractions", "giveaway", "modconfig", "modstats" -> Permission.MODERATE_MEMBERS;
            case "ban" -> Permission.BAN_MEMBERS;
            case "kick" -> Permission.KICK_MEMBERS;
            case "clear" -> Permission.MESSAGE_MANAGE;
            case "linkforce", "forceunlink", "rappel-bump", "bot-etat" -> Permission.ADMINISTRATOR;
            case "partenariat", "annonce", "miseajour", "event", "tournoi" -> Permission.MANAGE_CHANNEL;
            default -> null;
        };
        if (needed != null && !isOwner(member) && !member.hasPermission(needed)) {
            event.reply("Droits insuffisants pour cette action.").setEphemeral(true).queue();
            return;
        }
        switch (event.getName()) {
            case "help", "aide" -> handleHelp(event, member);
            case "warn", "mute", "kick", "ban", "infractions" ->
                    new ModerationCommands(plugin.getDiscordBot()).handle(event,member);
            case "clear" -> handleClear(event, member);
            case "stats", "status" -> handleStats(event);
            case "profile" -> handleProfile(event);
            case "balance", "bal" -> handleBalance(event, member);
            case "leaderboard", "classement" -> handleLeaderboard(event);
            case "fleaderboard", "fclassement" -> handleFactionLeaderboard(event);
            case "giveaway" -> giveawayManager.handleGiveaway(event, member);
            case "link", "pay", "daily", "journalier" -> accounts.handle(event, member, hasJoueurRole(member));
            case "linkforce" -> handleLinkForce(event, member);
            case "unlink" -> handleUnlink(event, member);
            case "forceunlink" -> handleForceUnlink(event, member);
            case "givevie" -> handleGiveVie(event, member);
            case "annonce" -> handleAnnonce(event, member);
            case "miseajour" -> handleMiseAJour(event, member);
            case "tournoi" -> handleTournoi(event, member);
            case "event" -> handleEvent(event, member);
            case "quiz" -> QuizCommand.start(event);
            case "paris" -> {
                var id = event.getOption("id");
                event.deferReply(true).queue(hook -> plugin.getDiscordBot().store().submit("paris",
                        db -> fr.cantale.plugin.database.EventBets.list(db, id == null ? null : id.getAsString(), null),
                        text -> hook.editOriginal(text + "\nMises en jeu avec `/events pari`.").setAllowedMentions(java.util.Set.of()).queue(),
                        () -> hook.editOriginal("Les paris sont indisponibles.").queue()));
            }
            case "defis" -> event.deferReply(true).queue(hook -> plugin.getDiscordBot().store().submit("défis",
                    db -> fr.cantale.plugin.discord.ChallengeBoard.read(db, config.getGuildId(), System.currentTimeMillis()),
                    text -> hook.editOriginal(text).setAllowedMentions(java.util.Set.of()).queue(),
                    () -> hook.editOriginal("Le classement est indisponible.").queue()));
            case "modstats" -> {
                int days = event.getOption("jours") == null ? 7 : event.getOption("jours").getAsInt();
                event.deferReply(true).queue(hook -> plugin.getDiscordBot().store().submit("tableau de modération",
                        db -> fr.cantale.plugin.discord.SupportHistory.summary(db, event.getGuild().getId(), days, System.currentTimeMillis()),
                        summary -> hook.editOriginal(summary.describe(days)).queue(),
                        () -> hook.editOriginal("Historique indisponible. Réessaie dans un instant.").queue()));
            }
            case "bot-etat" -> modConfigPanel.diagnose(event);
            case "rappel-bump" -> modConfigPanel.bump(event);
            case "modconfig" -> {
                if (modConfigPanel != null) modConfigPanel.openPanel(event);
                else event.reply("❌ Panel non initialisé.").setEphemeral(true).queue();
            }
            case "rules" -> handleRules(event, member);
            case "partenariat" -> handlePartenariat(event, member);
            case "msg" -> handleMsg(event, member);
            case "say" -> handleSay(event, member);
            case "off" -> handleOff(event, member);
            case "faq" -> handleFaq(event);
            case "faq-admin" -> handleFaqAdmin(event, member);
        }
    }

    private static final long OWNER_DISCORD_ID = 1122092101459517481L;

    private boolean isOwner(Member member) {
        return member != null && member.getIdLong() == OWNER_DISCORD_ID;
    }

    private boolean isStaff(Member member) {
        if (member == null) return false;
        if (isOwner(member)) return true;
        return member.getRoles().stream().anyMatch(r -> config.getStaffRoleIds().contains(r.getIdLong()));
    }

    private void handleRules(SlashCommandInteractionEvent event, Member member) {
        if (!isStaff(member)) {
            event.reply("❌ Cette commande est réservée au staff.").setEphemeral(true).queue();
            return;
        }
        if (!"setup".equals(event.getSubcommandName())) {
            event.reply("❌ Sous-commande inconnue.").setEphemeral(true).queue();
            return;
        }
        if (verificationListener == null) {
            event.reply("❌ Listener de vérification non initialisé.").setEphemeral(true).queue();
            return;
        }
        Guild guild = event.getGuild();
        if (guild == null) return;

        event.deferReply(true).queue(hook -> verificationListener.sendRulesPanel(guild, ok ->
                hook.editOriginal(ok ? "Panneau du règlement mis à jour." : "Panneau indisponible. Vérifie les droits.").queue()));
    }

    @Override
    public void onCommandAutoCompleteInteraction(@NotNull CommandAutoCompleteInteractionEvent event) {
        if (!event.getName().equals("faq") || event.getGuild() == null
                || event.getGuild().getIdLong() != config.getGuildId()) return;
        event.replyChoices(faqCore.suggestions(event.getFocusedOption().getValue(), event.getChannel().getId())
                .stream().map(e -> new net.dv8tion.jda.api.interactions.commands.Command.Choice(
                        e.getTitle(), e.getId())).toList()).queue();
    }

    private void handleFaq(SlashCommandInteractionEvent event) {
        var result = faqCore.lookup(option(event, "question"), event.getChannel().getId());
        if (result.clarify()) {
            String prefix = "faq:" + event.getUser().getId() + ":";
            event.reply("Quel sujet veux-tu consulter ?").setEphemeral(true)
                    .addActionRow(choice(prefix, result.first().entry()), choice(prefix, result.second().entry())).queue();
        } else if (result.answer() == null) {
            var choices = shortcuts(event.getUser().getId(), event.getChannel().getId());
            var response = event.reply("Je n’ai pas identifié un sujet précis. Choisis une rubrique ou reformule via /faq.")
                    .setEphemeral(true);
            if (!choices.isEmpty()) response.addActionRow(choices);
            response.queue();
        } else {
            event.replyEmbeds(faqEmbed(result.answer())).setEphemeral(true)
                    .addActionRow(feedbackButtons(event.getUser().getId(), event.getChannel().getId(), result.answer())).queue();
        }
    }

    private List<Button> shortcuts(String user, String channel) {
        return faqCore.getEntries().stream()
                .filter(e -> java.util.Set.of("ip","link","royaume_create","sell","support").contains(e.getId()))
                .filter(e -> FaqMatcher.visible(e, channel))
                .map(e -> choice("faq:" + user + ":",e)).toList();
    }

    private List<Button> feedbackButtons(String author, String channel, FaqEntry entry) {
        String prefix = "feedback:" + faqCore.feedback().open(author, channel, entry.getId()) + ":";
        return List.of(Button.success(prefix + "utile", "Utile"), Button.secondary(prefix + "non", "Pas résolu"),
                Button.primary(prefix + "staff", "Contacter le staff"));
    }

    private void feedback(ButtonInteractionEvent event) {
        String[] fields = event.getComponentId().split(":");
        String author = event.getUser().getId();
        String topic = fields.length == 3 ? faqCore.feedback().act(fields[1], author, event.getChannel().getId(), fields[2]) : null;
        if (topic == null) {
            event.reply("Choix expiré ou déjà utilisé. Reviens aux suggestions de /faq.").setEphemeral(true).queue();
            return;
        }
        String summary = fr.cantale.plugin.chatbot.faq.FaqFeedback.summary(topic, "Discord " + author);
        String prefix = "feedback:" + fields[1] + ":";
        switch (fields[2]) {
            case "utile" -> event.editMessage("Merci pour ton retour !").setComponents(List.of()).queue();
            case "non" -> event.reply("Précise ta recherche via /faq ou demande au staff de te recontacter.")
                    .setEphemeral(true).addActionRow(Button.primary(prefix + "staff", "Contacter le staff")).queue();
            case "staff" -> event.reply("Seul ce résumé sera transmis au staff\n" + summary).setEphemeral(true)
                    .addActionRow(Button.primary(prefix + "confirmer", "Confirmer l’envoi")).queue();
            case "confirmer" -> event.deferEdit().queue(hook -> plugin.getDiscordBot().staffRequest(summary, ok ->
                    hook.editOriginal(ok ? "Demande transmise au staff." : "Envoi impossible. Ouvre un ticket dans le salon support.")
                            .setComponents(List.of()).queue()));
        }
    }

    private static Button choice(String prefix, FaqEntry entry) {
        return Button.primary(prefix + entry.getId(), entry.getTitle());
    }

    private static net.dv8tion.jda.api.entities.MessageEmbed faqEmbed(FaqEntry entry) {
        return new EmbedBuilder().setTitle(entry.getTitle()).setDescription(entry.getResponse())
                .setFooter("Besoin d’aide humaine ? Utilise /faq support.").build();
    }

    private void chooseFaq(ButtonInteractionEvent event) {
        String prefix = "faq:" + event.getUser().getId() + ":";
        if (!event.getComponentId().startsWith(prefix)
                || event.getMessage().getTimeCreated().toInstant().plusSeconds(120).isBefore(Instant.now())) {
            event.reply("Choix expiré ou réservé à un autre joueur. Relance /faq.").setEphemeral(true).queue();
            return;
        }
        String id = event.getComponentId().substring(prefix.length());
        var entry = faqCore.getEntries().stream().filter(e -> e.getId().equals(id)
                && FaqMatcher.visible(e, event.getChannel().getId())).findFirst().orElse(null);
        if (entry == null) event.reply("Fiche indisponible. Relance /faq.").setEphemeral(true).queue();
        else event.editMessageEmbeds(faqEmbed(entry)).setContent("").setComponents(ActionRow.of(
                feedbackButtons(event.getUser().getId(), event.getChannel().getId(), entry))).queue();
    }

    private static String option(SlashCommandInteractionEvent event, String key) {
        var option = event.getOption(key);
        return option == null ? "" : option.getAsString().strip();
    }

    private void handleFaqAdmin(SlashCommandInteractionEvent event, Member member) {
        if (!isStaff(member)) {
            event.reply("Réservé au staff.").setEphemeral(true).queue();
            return;
        }
        event.deferReply(true).queue(hook -> plugin.runAsync(() -> {
            String result = faqCore.administer(option(event, "action"), option(event, "id"),
                    option(event, "triggers"), option(event, "response"));
            hook.editOriginalEmbeds(new EmbedBuilder().setDescription(result).build()).queue();
        }));
    }

    private void handleSay(SlashCommandInteractionEvent event, Member member) {
        if (!isOwner(member)) {
            event.reply("❌ Cette commande est réservée au propriétaire.").setEphemeral(true).queue();
            return;
        }
        String message = event.getOption("message").getAsString();
        event.deferReply(true).queue(hook -> event.getChannel().sendMessage(message).queue(
                ok -> hook.editOriginal("Message envoyé.").queue(),
                error -> hook.editOriginal("Envoi refusé.").queue()));
    }

    private void handleOff(SlashCommandInteractionEvent event, Member member) {
        if (!isOwner(member)) {
            event.reply("❌ Cette commande est réservée au propriétaire.").setEphemeral(true).queue();
            return;
        }
        event.reply("🔴 Arrêt du serveur Minecraft en cours...").setEphemeral(true).queue();

        Guild guild = event.getGuild();
        if (guild == null) {
            scheduleShutdown();
            return;
        }

        long statusChannelId = config.getMinecraftStatusChannelId();
        long maintenanceChannelId = config.getHostingAnnouncementsChannelId();
        long pingRoleId = config.getServerStatusPingRoleId();
        String ping = pingRoleId > 0 ? "<@&" + pingRoleId + "> " : "";

        // Message dans le salon status (joueurs)
        if (statusChannelId > 0) {
            GuildMessageChannel channel = guild.getChannelById(GuildMessageChannel.class, statusChannelId);
            if (channel != null) {
                try {
                    EmbedBuilder embed = new EmbedBuilder()
                        .setColor(Color.RED)
                        .setTitle("🛑 Serveur Minecraft hors-ligne")
                        .setDescription("Le serveur Cantale vient d'être arrêté par <@" + OWNER_DISCORD_ID + ">.")
                        .setTimestamp(Instant.now());
                    channel.sendMessage(ping + "**Le serveur Minecraft est OFF !**")
                        .setEmbeds(embed.build()).complete();
                    plugin.getLogger().info("[Discord] /off : message status envoyé dans " + statusChannelId);
                } catch (Exception e) {
                    plugin.getLogger().warning("[Discord] /off : échec envoi message status : " + e.getMessage());
                }
            } else {
                plugin.getLogger().warning("[Discord] /off : salon status " + statusChannelId + " introuvable.");
            }
        }

        // Message dans le salon maintenance (hosting-announcements) si configuré et différent du status
        if (maintenanceChannelId > 0 && maintenanceChannelId != statusChannelId) {
            GuildMessageChannel channel = guild.getChannelById(GuildMessageChannel.class, maintenanceChannelId);
            if (channel != null) {
                try {
                    EmbedBuilder embed = new EmbedBuilder()
                        .setColor(Color.ORANGE)
                        .setTitle("🛠️ Maintenance manuelle — serveur OFF")
                        .setDescription("Le serveur a été arrêté manuellement par <@" + OWNER_DISCORD_ID + ">.")
                        .setTimestamp(Instant.now());
                    channel.sendMessage(ping + "**Le serveur Minecraft est hors-ligne pour maintenance.**")
                        .setEmbeds(embed.build()).complete();
                    plugin.getLogger().info("[Discord] /off : message maintenance envoyé dans " + maintenanceChannelId);
                } catch (Exception e) {
                    plugin.getLogger().warning("[Discord] /off : échec envoi message maintenance : " + e.getMessage());
                }
            } else {
                plugin.getLogger().warning("[Discord] /off : salon maintenance " + maintenanceChannelId + " introuvable.");
            }
        }

        scheduleShutdown();
    }

    private void scheduleShutdown() {
        plugin.runSync(() -> plugin.shutdownMinecraft());
    }

    @Override
    public void onStringSelectInteraction(@NotNull net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent event) {
        if (event.getGuild() != null && event.getGuild().getIdLong() == config.getGuildId()) giveawayManager.handleSelect(event);
    }

    private void handlePartenariat(SlashCommandInteractionEvent event, Member moderator) {
        String message = event.getOption("message").getAsString();
        String titre = event.getOption("titre").getAsString();
        Member target = event.getOption("membre") != null ? event.getOption("membre").getAsMember() : null;

        Guild guild = event.getGuild();
        if (guild == null) return;

        long announceChannelId = config.getPartnershipsChannelId();
        long pingRoleId = config.getPartnerRoleId();
        long forumId = config.getPartnershipsChannelId();
        long partnerRoleId = config.getPartnerRoleId();

        String formatted = formatAnnounceMessage(message);

        event.deferReply(true).queue(hook -> {
            try {
                var announce = guild.getChannelById(net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel.class,announceChannelId);
                var forum = guild.getForumChannelById(forumId);
                net.dv8tion.jda.api.requests.RestAction<?> publish;
                if (announce != null) publish = announce.sendMessage("<@&" + pingRoleId + "> **" + titre + "**\n" + formatted);
                else if (forum != null) publish = forum.createForumPost(titre,
                        new net.dv8tion.jda.api.utils.messages.MessageCreateBuilder().setContent(formatted).build());
                else { hook.editOriginal("Salon partenariat indisponible.").queue(); return; }
                publish.queue(ok -> {
                    var role = guild.getRoleById(partnerRoleId);
                    if (target == null) hook.editOriginal("Partenariat publié.").queue();
                    else if (role == null || !guild.getSelfMember().canInteract(role))
                        hook.editOriginal("Publié, rôle indisponible.").queue();
                    else guild.addRoleToMember(target, role).queue(
                            done -> hook.editOriginal("Partenariat publié et rôle attribué.").queue(),
                            error -> hook.editOriginal("Publié, attribution du rôle refusée.").queue());
                }, error -> hook.editOriginal("Publication refusée.").queue());
            } catch (RuntimeException error) { hook.editOriginal("Publication indisponible.").queue(); }
        });
    }

    private void handleHelp(SlashCommandInteractionEvent event, Member member) {
        EmbedBuilder embed = new EmbedBuilder()
            .setColor(new Color(0x1A1A1A))
            .setTitle(fr.cantale.plugin.discord.DiscordHelp.title())
            .setDescription(fr.cantale.plugin.discord.DiscordHelp.playerBody())
            .setFooter("Cantale — Saison 1 · play.cantale.world", null)
            .setTimestamp(Instant.now());
        if (isStaff(member)) {
            embed.addField("Staff", fr.cantale.plugin.discord.DiscordHelp.staffBody(), false);
        }
        event.replyEmbeds(embed.build()).setEphemeral(true).queue();
    }

    private void handleClear(SlashCommandInteractionEvent event, Member moderator) {
        int amount = Math.clamp(event.getOption("nombre").getAsInt(),1,100);
        if (!(event.getChannel() instanceof TextChannel channel)
                || !moderator.hasPermission(channel,Permission.MESSAGE_MANAGE)) {
            event.reply("Salon ou droits incompatibles.").setEphemeral(true).queue();
            return;
        }
        event.deferReply(true).queue(hook -> channel.getHistory().retrievePast(amount).queue(messages -> {
            if (messages.isEmpty()) { hook.editOriginal("Aucun message à retirer.").queue(); return; }
            try {
                var request = messages.size()==1 ? messages.getFirst().delete() : channel.deleteMessages(messages);
                request.queue(ok -> {
                    hook.editOriginal(messages.size() + " messages supprimés.").queue();
                    logModAction(event.getGuild(),"Nettoyage",Color.GRAY, channel.getAsMention() + " · "
                            + messages.size() + " · " + moderator.getAsMention(),null,moderator);
                }, error -> hook.editOriginal("Suppression refusée. Vérifie les droits et l’âge des messages.").queue());
            } catch (RuntimeException error) { hook.editOriginal("Impossible de supprimer cette sélection.").queue(); }
        }, error -> hook.editOriginal("Historique inaccessible.").queue()));
    }

    private void handleStats(SlashCommandInteractionEvent event) {
        event.deferReply().queue(hook -> plugin.runSync(() -> {
            var bot = plugin.getDiscordBot();
            if (bot == null) {
                hook.editOriginal("Statut indisponible.").queue();
                return;
            }
            hook.editOriginalEmbeds(bot.buildLiveStatsEmbed().build()).queue(message ->
                    bot.registerLiveStatsMessage(message.getChannel().getIdLong(), message.getIdLong()));
        }));
    }

    private void handleProfile(SlashCommandInteractionEvent event) {
        String name = event.getOption("pseudo").getAsString();
        event.deferReply().queue();

        plugin.runAsync(() -> {
            try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection();
                 java.sql.PreparedStatement stmt = conn.prepareStatement(
                     "SELECT "+fr.cantale.plugin.database.WealthPrivacy.MASKED+", kills, deaths FROM players WHERE LOWER(username) = LOWER(?)")) {
                stmt.setString(1, name);
                java.sql.ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    double balance = rs.getDouble("balance");
                    boolean hidden=rs.wasNull();
                    int kills = rs.getInt("kills");
                    int deaths = rs.getInt("deaths");
                    double kd = deaths > 0 ? (double) kills / deaths : kills;

                    EmbedBuilder embed = new EmbedBuilder()
                        .setColor(Color.BLUE)
                        .setTitle("🎮 Profil — " + name)
                        .addField("💰 Cantox", hidden?"Privée":String.format("%.0f", balance), true)
                        .addField("⚔️ Kills", String.valueOf(kills), true)
                        .addField("💀 Deaths", String.valueOf(deaths), true)
                        .addField("📊 K/D", String.format("%.2f", kd), true)
                        .setTimestamp(Instant.now());
                    plugin.runSync(() -> event.getHook().editOriginalEmbeds(embed.build()).queue());
                } else {
                    plugin.runSync(() -> event.getHook().editOriginal("❌ Joueur non trouvé.").queue());
                }
            } catch (Exception e) {
                plugin.getLogger().warning("[Discord] /profile error: " + e.getMessage());
                plugin.runSync(() -> event.getHook().editOriginal("❌ Erreur lors de la récupération du profil.").queue());
            }
        });
    }

    private void handleBalance(SlashCommandInteractionEvent event, Member member) {
        if (!hasJoueurRole(member)) {
            event.reply("❌ Tu dois lier ton compte Minecraft avec `/link` pour utiliser cette commande.").setEphemeral(true).queue();
            return;
        }
        String discordId = member.getId();
        event.deferReply(true).queue();

        plugin.runAsync(() -> {
            try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection()) {
                String uuid = getUuidFromDiscordId(conn, discordId);
                if (uuid == null) {
                    plugin.runSync(() -> event.getHook().editOriginal("❌ Ton compte n'est pas lié. Fais `/link` d'abord.").queue());
                    return;
                }

                String username = getPlayerNameFromUuid(conn, uuid);
                double balance;
                try (java.sql.PreparedStatement stmt = conn.prepareStatement("SELECT balance FROM players WHERE uuid = ?")) {
                    stmt.setString(1, uuid);
                    java.sql.ResultSet rs = stmt.executeQuery();
                    if (!rs.next()) {
                        plugin.runSync(() -> event.getHook().editOriginal("❌ Joueur introuvable.").queue());
                        return;
                    }
                    balance = rs.getDouble("balance");
                }

                double finalBalance = balance;
                plugin.runSync(() -> {
                    EmbedBuilder embed = new EmbedBuilder()
                        .setColor(Color.GREEN)
                        .setTitle("💰 Solde Cantox")
                        .setDescription("**" + (username != null ? username : "Inconnu") + "** : **" + String.format("%.0f", finalBalance) + "** Cantox")
                        .setTimestamp(Instant.now());
                    event.getHook().editOriginalEmbeds(embed.build()).queue();
                });
            } catch (Exception e) {
                plugin.getLogger().warning("[Discord] /balance error: " + e.getMessage());
                plugin.runSync(() -> event.getHook().editOriginal("❌ Erreur lors de la récupération du solde.").queue());
            }
        });
    }

    private void handleLeaderboard(SlashCommandInteractionEvent event) {
        String category = event.getOption("categorie").getAsString().toLowerCase();
        event.deferReply().queue();

        plugin.runAsync(() -> {
            String column = switch (category) {
                case "kills" -> "kills";
                case "playtime" -> "playtime";
                case "chat_reactions" -> "chat_reactions";
                default -> "balance";
            };
            String title = switch (category) {
                case "kills" -> "⚔️ Classement — Kills";
                case "playtime" -> "⏱️ Classement — Temps de jeu";
                case "chat_reactions" -> "💬 Classement — Réactions Chat";
                default -> "💰 Classement — Argent";
            };
            java.awt.Color color = switch (category) {
                case "kills" -> Color.RED;
                case "playtime" -> Color.CYAN;
                case "chat_reactions" -> Color.MAGENTA;
                default -> Color.GREEN;
            };

            String sql = "SELECT username, " + column + " FROM "
                    + (column.equals("balance")?fr.cantale.plugin.database.WealthPrivacy.PUBLIC_PLAYERS:"players")
                    + PublicRankingExclusions.whereExclude("username", "uuid")
                    + " ORDER BY " + column + " DESC LIMIT 10";
            java.util.List<String> lines = new java.util.ArrayList<>();
            String[] medals = {"🥇", "🥈", "🥉", "4️⃣", "5️⃣", "6️⃣", "7️⃣", "8️⃣", "9️⃣", "🔟"};

            try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection();
                 java.sql.PreparedStatement stmt = conn.prepareStatement(sql);
                 java.sql.ResultSet rs = stmt.executeQuery()) {
                int rank = 0;
                while (rs.next()) {
                    String name = rs.getString("username");
                    double value = rs.getDouble(column);
                    String display;
                    if (category.equals("playtime")) {
                        long seconds = (long) value;
                        long hours = seconds / 3600;
                        long minutes = (seconds % 3600) / 60;
                        display = hours + "h " + minutes + "min";
                    } else {
                        display = String.format("%.0f", value);
                    }
                    lines.add(medals[rank] + " **" + name + "** — " + display);
                    rank++;
                }
            } catch (Exception e) {
                plugin.getLogger().warning("[Discord] /leaderboard error: " + e.getMessage());
            }

            plugin.runSync(() -> {
                EmbedBuilder embed = new EmbedBuilder()
                    .setColor(color)
                    .setTitle(title)
                    .setDescription(lines.isEmpty() ? "Aucune donnée disponible." : String.join("\n", lines))
                    .setFooter("Top 10 — Cantale", null)
                    .setTimestamp(Instant.now());
                event.getHook().editOriginalEmbeds(embed.build()).queue();
            });
        });
    }

    private void handleFactionLeaderboard(SlashCommandInteractionEvent event) {
        String category = event.getOption("categorie").getAsString().toLowerCase();
        event.deferReply().queue();

        plugin.runAsync(() -> {
            java.util.List<String> lines = new java.util.ArrayList<>();
            String[] medals = {"🥇", "🥈", "🥉", "4️⃣", "5️⃣", "6️⃣", "7️⃣", "8️⃣", "9️⃣", "🔟"};
            String title;
            java.awt.Color color;
            if ("argent".equals(category) || "eco".equals(category) || "economie".equals(category)
                    || "pvp".equals(category) || "build".equals(category) || "events".equals(category)) {
                var board = switch (category) {
                    case "pvp" -> fr.cantale.plugin.discord.host.DiscordHost.Board.PVP;
                    case "build" -> fr.cantale.plugin.discord.host.DiscordHost.Board.BUILD;
                    case "events" -> fr.cantale.plugin.discord.host.DiscordHost.Board.EVENTS;
                    default -> fr.cantale.plugin.discord.host.DiscordHost.Board.ECO;
                };
                title = switch (board) {
                    case PVP -> "⚔️ Classement Royaumes — PvP";
                    case BUILD -> "🏰 Classement Royaumes — Build";
                    case EVENTS -> "🎯 Classement Royaumes — Events";
                    case ECO -> "💰 Classement Royaumes — Économie";
                };
                color = switch (board) {
                    case PVP -> Color.RED;
                    case BUILD -> Color.ORANGE;
                    case EVENTS -> Color.CYAN;
                    case ECO -> Color.GREEN;
                };
                {
                    int rank = 0;
                    for (var entry : plugin.kingdomTop(board.name(), 10)) {
                        lines.add(medals[rank] + " **" + entry.name() + "** — " + String.format("%.0f", entry.score()));
                        rank++;
                    }
                }
            } else {
                title = "💰 Classement Royaumes — Argent";
                color = Color.GREEN;
            }

            plugin.runSync(() -> {
                EmbedBuilder embed = new EmbedBuilder()
                    .setColor(color)
                    .setTitle(title)
                    .setDescription(lines.isEmpty() ? "Aucun royaume disponible." : String.join("\n", lines))
                    .setFooter("Top 10 — Cantale", null)
                    .setTimestamp(Instant.now());
                event.getHook().editOriginalEmbeds(embed.build()).queue();
            });
        });
    }

    private void handleLinkForce(SlashCommandInteractionEvent event, Member member) {
        if (!member.hasPermission(Permission.ADMINISTRATOR) && !isOwner(member)) {
            event.reply("❌ Cette commande est réservée aux administrateurs.").setEphemeral(true).queue();
            return;
        }

        String pseudo = event.getOption("pseudo").getAsString();
        String discordId = event.getOption("discord_id").getAsString().trim();

        event.deferReply(true).queue();

        plugin.runAsync(() -> {
            String discordUsername = null;
            String discordDisplayName = null;
            try {
                User targetUser = event.getJDA().retrieveUserById(discordId).complete();
                if (targetUser != null) {
                    discordUsername = targetUser.getName();
                    discordDisplayName = targetUser.getGlobalName() != null
                        ? targetUser.getGlobalName()
                        : targetUser.getName();
                }
            } catch (Exception ignored) {
                // ID invalide ou utilisateur introuvable : le service validera le snowflake
            }

            fr.cantale.plugin.discord.DiscordLinkService linkService =
                plugin.getDiscordLinkService();
            fr.cantale.plugin.discord.DiscordLinkService.ForceLinkResult result =
                linkService.forceLink(pseudo, discordId, discordUsername, discordDisplayName);

            plugin.runSync(() -> {
                if (result.success()) {
                    plugin.getLogger().info("[LinkForce] Discord " + member.getUser().getName()
                        + " a lié " + result.player().username() + " ↔ " + result.discordId());
                    event.getHook().editOriginal("✅ " + result.message()).queue();
                } else {
                    event.getHook().editOriginal("❌ " + result.message()).queue();
                }
            });
        });
    }

    private void handleUnlink(SlashCommandInteractionEvent event, Member member) {
        boolean confirmer = event.getOption("confirmer") != null && event.getOption("confirmer").getAsBoolean();
        if (!confirmer) {
            event.reply("⚠️ Pour délier ton compte Minecraft, relance `/unlink` avec **confirmer = Vrai**.")
                .setEphemeral(true).queue();
            return;
        }

        event.deferReply(true).queue();
        plugin.runAsync(() -> {
            fr.cantale.plugin.discord.DiscordLinkService linkService =
                plugin.getDiscordLinkService();
            fr.cantale.plugin.discord.DiscordLinkService.UnlinkResult result =
                linkService.unlinkByDiscordId(member.getId());

            plugin.runSync(() -> {
                if (result.success()) {
                    plugin.getLogger().info("[Unlink] Discord " + member.getUser().getName()
                        + " a délié " + result.playerName());
                    event.getHook().editOriginal("✅ " + result.message()).queue();
                } else {
                    event.getHook().editOriginal("❌ " + result.message()).queue();
                }
            });
        });
    }

    private void handleForceUnlink(SlashCommandInteractionEvent event, Member member) {
        if (!member.hasPermission(Permission.ADMINISTRATOR) && !isOwner(member)) {
            event.reply("❌ Cette commande est réservée aux administrateurs.").setEphemeral(true).queue();
            return;
        }

        String pseudo = event.getOption("pseudo").getAsString();
        event.deferReply(true).queue();

        plugin.runAsync(() -> {
            fr.cantale.plugin.discord.DiscordLinkService linkService =
                plugin.getDiscordLinkService();
            fr.cantale.plugin.discord.DiscordLinkService.UnlinkResult result =
                linkService.unlinkByMinecraftName(pseudo);

            plugin.runSync(() -> {
                if (result.success()) {
                    plugin.getLogger().info("[ForceUnlink] Discord " + member.getUser().getName()
                        + " a délié " + result.playerName());
                    event.getHook().editOriginal("✅ " + result.message()).queue();
                } else {
                    event.getHook().editOriginal("❌ " + result.message()).queue();
                }
            });
        });
    }

    private void handleGiveVie(SlashCommandInteractionEvent event, Member member) {
        if (!plugin.isLivesGameplayEnabled()) {
            event.reply("Les vies sont retirées en Saison 1. Le respawn est libre.").setEphemeral(true).queue();
            return;
        }
        if (!hasJoueurRole(member)) {
            event.reply("❌ Tu dois lier ton compte Minecraft avec `/link` pour utiliser cette commande.").setEphemeral(true).queue();
            return;
        }
        String targetName = event.getOption("joueur").getAsString();
        int amount = event.getOption("nombre").getAsInt();
        if (amount < 1 || amount > 5) {
            event.reply("❌ Nombre de vies invalide (1-5).").setEphemeral(true).queue();
            return;
        }
        String discordId = member.getId();

        plugin.runAsync(() -> {
            try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection()) {
                String senderUuid = getUuidFromDiscordId(conn, discordId);
                if (senderUuid == null) {
                    plugin.runSync(() -> event.reply("❌ Ton compte n'est pas lié. Fais `/link` d'abord.").setEphemeral(true).queue());
                    return;
                }

                // Vérifier vies du sender
                int senderLives;
                try (java.sql.PreparedStatement stmt = conn.prepareStatement("SELECT lives FROM players WHERE uuid = ?")) {
                    stmt.setString(1, senderUuid);
                    java.sql.ResultSet rs = stmt.executeQuery();
                    if (!rs.next()) { plugin.runSync(() -> event.reply("❌ Joueur introuvable.").setEphemeral(true).queue()); return; }
                    senderLives = rs.getInt("lives");
                }
                if (senderLives <= amount) {
                    plugin.runSync(() -> event.reply("❌ Tu n'as pas assez de vies. Vies actuelles: " + senderLives).setEphemeral(true).queue());
                    return;
                }

                final String[] targetUuidHolder = new String[1];
                try (java.sql.PreparedStatement stmt = conn.prepareStatement("SELECT uuid FROM players WHERE username = ? COLLATE utf8mb4_general_ci")) {
                    stmt.setString(1, targetName);
                    java.sql.ResultSet rs = stmt.executeQuery();
                    if (rs.next()) targetUuidHolder[0] = rs.getString("uuid");
                }
                if (targetUuidHolder[0] == null) {
                    plugin.runSync(() -> event.reply("❌ Joueur cible non trouvé.").setEphemeral(true).queue());
                    return;
                }
                if (targetUuidHolder[0].equals(senderUuid)) {
                    plugin.runSync(() -> event.reply("❌ Tu ne peux pas te donner des vies à toi-même.").setEphemeral(true).queue());
                    return;
                }

                // Transfert vies
                try (java.sql.PreparedStatement stmt = conn.prepareStatement("UPDATE players SET lives = lives - ? WHERE uuid = ?")) {
                    stmt.setInt(1, amount); stmt.setString(2, senderUuid); stmt.executeUpdate();
                }
                try (java.sql.PreparedStatement stmt = conn.prepareStatement("UPDATE players SET lives = lives + ? WHERE uuid = ?")) {
                    stmt.setInt(1, amount); stmt.setString(2, targetUuidHolder[0]); stmt.executeUpdate();
                }

                plugin.runSync(() -> {
                    plugin.notifyOnlinePlayer(java.util.UUID.fromString(targetUuidHolder[0]),
                            "§8[§6Cantale§8] §e" + member.getEffectiveName() + " §7(Discord) t'a donné §6" + amount + " §7vie(s) !");
                    event.reply("✅ Tu as donné **" + amount + "** vie(s) à **" + targetName + "** !").setEphemeral(true).queue();
                });

            } catch (Exception e) {
                plugin.getLogger().warning("[Discord] /givevie error: " + e.getMessage());
                plugin.runSync(() -> event.reply("❌ Erreur lors du transfert.").setEphemeral(true).queue());
            }
        });
    }

    private String getUuidFromDiscordId(java.sql.Connection conn, String discordId) throws java.sql.SQLException {
        try (java.sql.PreparedStatement stmt = conn.prepareStatement("SELECT uuid FROM discord_links WHERE discord_id = ?")) {
            stmt.setString(1, discordId);
            java.sql.ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getString("uuid");
        }
        return null;
    }

    private String getPlayerNameFromUuid(java.sql.Connection conn, String uuid) throws java.sql.SQLException {
        try (java.sql.PreparedStatement stmt = conn.prepareStatement("SELECT username FROM players WHERE uuid = ?")) {
            stmt.setString(1, uuid);
            java.sql.ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getString("username");
        }
        return null;
    }

    private boolean hasJoueurRole(Member member) {
        if (member == null) return false;
        return member.getRoles().stream().anyMatch(r -> r.getIdLong() == 1504909677786300577L);
    }


    private void logModAction(Guild guild, String title, Color color, String description, User target, Member moderator) {
        TextChannel logs = guild.getTextChannelById(config.getModLogsChannelId());
        if (logs == null) return;

        EmbedBuilder embed = new EmbedBuilder()
            .setColor(color)
            .setTitle(title)
            .setDescription(description)
            .setTimestamp(Instant.now());

        if (target != null) {
            embed.setFooter("ID cible: " + target.getId(), target.getEffectiveAvatarUrl());
        }

        logs.sendMessageEmbeds(embed.build()).queue();
    }

    /**
     * Mise en forme commune des commandes d'annonce (annonce, mise à jour, tournoi,
     * événement, partenariat), désormais envoyées en texte brut plutôt qu'en embed.
     * Le champ STRING d'une slash command est un champ mono-ligne : Entrée envoie la
     * commande au lieu d'insérer un saut de ligne. Le staff tape donc "\n" à la main
     * pour aérer son texte — sans cette conversion, ça s'afficherait littéralement
     * comme "\n" au lieu d'un vrai retour à la ligne.
     */
    private String formatAnnounceMessage(String message) {
        return message.replace("\\n", "\n");
    }

    private void handleAnnonce(SlashCommandInteractionEvent event, Member member) {
        String message = event.getOption("message").getAsString();

        net.dv8tion.jda.api.entities.channel.middleman.MessageChannel channel;
        if (event.getOption("salon") != null) {
            net.dv8tion.jda.api.entities.channel.Channel ch = event.getOption("salon").getAsChannel();
            if (ch instanceof net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) {
                channel = (net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) ch;
            } else {
                event.reply("❌ Le salon sélectionné n'est pas un salon texte.").setEphemeral(true).queue();
                return;
            }
        } else {
            net.dv8tion.jda.api.entities.channel.Channel ch = event.getGuild().getGuildChannelById(config.getAnnouncementsChannelId());
            if (ch instanceof net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) {
                channel = (net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) ch;
            } else {
                event.reply("❌ Salon d'annonces non configuré ou introuvable.").setEphemeral(true).queue();
                return;
            }
        }

        long pingRoleId = config.getAnnouncementsPingRoleId();
        String ping = pingRoleId > 0 ? "<@&" + pingRoleId + "> " : "";

        event.deferReply(true).queue(hook -> channel.sendMessage(ping + "**Nouvelle annonce du serveur Cantale !**\n\n" + formatAnnounceMessage(message)).queue(
                ok -> hook.editOriginal("✅ Annonce publiée dans " + channel.getAsMention()).queue(),
                error -> hook.editOriginal("Publication refusée. Vérifie le salon et les droits.").queue()));
    }

    private void handleMiseAJour(SlashCommandInteractionEvent event, Member member) {
        String message = event.getOption("message").getAsString();

        net.dv8tion.jda.api.entities.channel.middleman.MessageChannel channel;
        if (event.getOption("salon") != null) {
            net.dv8tion.jda.api.entities.channel.Channel ch = event.getOption("salon").getAsChannel();
            if (ch instanceof net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) {
                channel = (net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) ch;
            } else {
                event.reply("❌ Le salon sélectionné n'est pas un salon texte.").setEphemeral(true).queue();
                return;
            }
        } else {
            net.dv8tion.jda.api.entities.channel.Channel ch = event.getGuild().getGuildChannelById(config.getAnnouncementsChannelId());
            if (ch instanceof net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) {
                channel = (net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) ch;
            } else {
                event.reply("❌ Salon d'annonces non configuré ou introuvable.").setEphemeral(true).queue();
                return;
            }
        }

        long pingRoleId = config.getUpdatePingRoleId();
        String ping = pingRoleId > 0 ? "<@&" + pingRoleId + "> " : "";

        event.deferReply(true).queue(hook -> channel.sendMessage(ping + "**Nouvelle mise à jour du serveur !**\n\n" + formatAnnounceMessage(message)).queue(
                ok -> hook.editOriginal("✅ Mise à jour publiée dans " + channel.getAsMention()).queue(),
                error -> hook.editOriginal("Publication refusée. Vérifie le salon et les droits.").queue()));
    }

    private void handleTournoi(SlashCommandInteractionEvent event, Member member) {
        String message = event.getOption("message").getAsString();

        net.dv8tion.jda.api.entities.channel.middleman.MessageChannel channel;
        if (event.getOption("salon") != null) {
            net.dv8tion.jda.api.entities.channel.Channel ch = event.getOption("salon").getAsChannel();
            if (ch instanceof net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) {
                channel = (net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) ch;
            } else {
                event.reply("❌ Le salon sélectionné n'est pas un salon texte.").setEphemeral(true).queue();
                return;
            }
        } else {
            net.dv8tion.jda.api.entities.channel.Channel ch = event.getGuild().getGuildChannelById(config.getAnnouncementsChannelId());
            if (ch instanceof net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) {
                channel = (net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) ch;
            } else {
                event.reply("❌ Salon d'annonces non configuré ou introuvable.").setEphemeral(true).queue();
                return;
            }
        }

        long pingRoleId = config.getTournamentPingRoleId();
        String ping = pingRoleId > 0 ? "<@&" + pingRoleId + "> " : "";

        event.deferReply(true).queue(hook -> channel.sendMessage(ping + "**Un tournoi est organisé sur Cantale !**\n\n" + formatAnnounceMessage(message)).queue(
                ok -> hook.editOriginal("✅ Tournoi annoncé dans " + channel.getAsMention()).queue(),
                error -> hook.editOriginal("Publication refusée. Vérifie le salon et les droits.").queue()));
    }

    private void handleEvent(SlashCommandInteractionEvent event, Member member) {
        String message = event.getOption("message").getAsString();

        net.dv8tion.jda.api.entities.channel.middleman.MessageChannel channel;
        if (event.getOption("salon") != null) {
            net.dv8tion.jda.api.entities.channel.Channel ch = event.getOption("salon").getAsChannel();
            if (ch instanceof net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) {
                channel = (net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) ch;
            } else {
                event.reply("❌ Le salon sélectionné n'est pas un salon texte.").setEphemeral(true).queue();
                return;
            }
        } else {
            long eventsChannelId = config.getEventsChannelId();
            net.dv8tion.jda.api.entities.channel.Channel ch = event.getGuild().getGuildChannelById(eventsChannelId);
            if (ch instanceof net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) {
                channel = (net.dv8tion.jda.api.entities.channel.middleman.MessageChannel) ch;
            } else {
                event.reply("❌ Salon événements non configuré ou introuvable.").setEphemeral(true).queue();
                return;
            }
        }

        long pingRoleId = config.getEventPingRoleId();
        String ping = pingRoleId > 0 ? "<@&" + pingRoleId + "> " : "";

        event.deferReply(true).queue(hook -> channel.sendMessage(ping + "**Un événement a lieu sur Cantale !**\n\n" + formatAnnounceMessage(message)).queue(
                ok -> hook.editOriginal("✅ Événement annoncé dans " + channel.getAsMention()).queue(),
                error -> hook.editOriginal("Publication refusée. Vérifie le salon et les droits.").queue()));
    }

    // ─── Discord /msg → Minecraft ───

    private void handleMsg(SlashCommandInteractionEvent event, Member member) {
        String targetName = event.getOption("joueur").getAsString();
        String message = event.getOption("message").getAsString();

        event.deferReply(true).queue(hook -> plugin.runSync(() -> {
            hook.editOriginal(plugin.privateMessage(targetName, null, member.getEffectiveName(), message, member.getId())).queue();
        }));
    }

    // ─── Bouton "Répondre" depuis les MP Discord ───

    @Override
    public void onButtonInteraction(@NotNull ButtonInteractionEvent event) {
        if (event.getGuild() != null && event.getGuild().getIdLong() != config.getGuildId()) return;
        if (event.getGuild() != null && event.getComponentId().startsWith("quiz:")) {
            QuizCommand.answer(event, plugin.getDiscordBot().activity());
            return;
        }
        if (event.getGuild() != null && event.getComponentId().startsWith("feedback:")) {
            feedback(event);
            return;
        }
        if (event.getGuild() != null && event.getComponentId().startsWith("faq:")) {
            chooseFaq(event);
            return;
        }
        if (event.getGuild() != null && giveawayManager.handlesButton(event)) {
            giveawayManager.handleButton(event);
            return;
        }

        String componentId = event.getComponentId();
        if (event.getGuild() != null || !componentId.startsWith("mc_reply:")) return;

        String key = componentId.substring("mc_reply:".length());
        if (plugin.getDiscordBot().replies().resolveDiscord(event.getUser().getId(), key) == null) {
            event.reply("Réponse expirée. Utilise /msg sur le serveur Discord.").setEphemeral(true).queue();
            return;
        }

        // Ouvrir un Modal pour saisir le message
        TextInput messageInput = TextInput.create("reply_message", "Message", TextInputStyle.PARAGRAPH)
            .setPlaceholder("Votre réponse...")
            .setRequired(true)
            .setMinLength(1)
            .setMaxLength(500)
            .build();

        Modal modal = Modal.create("mc_reply_modal:" + key, "Répondre en privé")
            .addActionRow(messageInput)
            .build();

        event.replyModal(modal).queue();
    }

    @Override
    public void onModalInteraction(@NotNull ModalInteractionEvent event) {
        if (event.getGuild() != null && event.getGuild().getIdLong() == config.getGuildId() && giveawayManager.handlesModal(event)) {
            giveawayManager.handleModal(event);
            return;
        }

        String modalId = event.getModalId();
        if (event.getGuild() != null || !modalId.startsWith("mc_reply_modal:")) return;
        var targetId = plugin.getDiscordBot().replies().resolveDiscord(event.getUser().getId(),
                modalId.substring("mc_reply_modal:".length()));
        if (targetId == null) {
            event.reply("Ce bouton a expiré. Utilise /msg.").setEphemeral(true).queue();
            return;
        }
        String message = event.getValue("reply_message").getAsString();
        String sender = event.getUser().getName();
        event.deferReply(true).queue(hook -> plugin.runSync(() -> {
            hook.editOriginal(plugin.privateMessage(null, targetId, sender, message, event.getUser().getId())).queue();
        }));
    }
}
