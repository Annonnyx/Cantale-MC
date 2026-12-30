package fr.cantale.plugin.discord.listeners;

import fr.cantale.plugin.discord.DiscordConfig;
import fr.cantale.plugin.discord.SupportHistory;
import fr.cantale.plugin.discord.BotStore;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.interactions.InteractionHook;
import java.util.Set;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import net.dv8tion.jda.api.interactions.components.selections.StringSelectMenu;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Système de tickets Discord pour le support Cantale.
 *
 * Convention de nommage (compatible normalisation Discord — pas de crochets) :
 *  - Ouvert : "open-&lt;raison&gt;-&lt;demandeur&gt;"
 *  - Fermé  : "closed-&lt;raison&gt;-&lt;demandeur&gt;"
 * À chaque fermeture/réouverture le nom est entièrement réécrit (seul le
 * statut open/closed change côté intention ; raison + demandeur viennent du
 * topic / du membre, jamais d'une concaténation sur l'ancien nom).
 * Le topic stocke "ticket:&lt;ownerId&gt;:&lt;raison&gt;".
 */
public class TicketListener extends ListenerAdapter {

    private static final long SUPPORT_CATEGORY_ID = 1504899461401546954L;
    private static final long CLOSED_CATEGORY_ID = 1513940161682211076L;
    private static final String OPEN_STATUS = "open";
    private static final String CLOSED_STATUS = "closed";
    private static final String TOPIC_PREFIX = "ticket:";
    private static final int MAX_NAME_LENGTH = 100;
    private static final EnumSet<Permission> OPEN_PERMS =
        EnumSet.of(Permission.VIEW_CHANNEL, Permission.MESSAGE_SEND, Permission.MESSAGE_ATTACH_FILES);

    private final DiscordConfig config;

    private final fr.cantale.plugin.discord.DiscordPanels panels;
    private final fr.cantale.plugin.discord.BotStore store;
    public TicketListener(DiscordConfig config, fr.cantale.plugin.discord.BotStore store) {
        this.store = store;
        this.panels = new fr.cantale.plugin.discord.DiscordPanels(store);
        this.config = config;
    }

    public static net.dv8tion.jda.api.interactions.commands.build.SlashCommandData command() {
        return Commands.slash("ticket", "Gestion des tickets support")
            .addSubcommands(
                new net.dv8tion.jda.api.interactions.commands.build.SubcommandData("setup", "Envoyer le panel de création de ticket dans le salon support"),
                new net.dv8tion.jda.api.interactions.commands.build.SubcommandData("prendre", "Prendre en charge ce ticket"),
                new net.dv8tion.jda.api.interactions.commands.build.SubcommandData("attente", "Attendre la réponse du joueur"),
                new net.dv8tion.jda.api.interactions.commands.build.SubcommandData("suivi", "Afficher les étapes de traitement"),
                new net.dv8tion.jda.api.interactions.commands.build.SubcommandData("close", "Fermer le ticket actuel")
            )
            .setDefaultPermissions(DefaultMemberPermissions.ENABLED);
    }

    /** Envoie le message de création de ticket dans le salon support. */
    private void sendTicketPanel(TextChannel channel, InteractionHook hook) {
        EmbedBuilder embed = new EmbedBuilder()
            .setColor(Color.MAGENTA)
            .setTitle("🎫 Support Cantale")
            .setDescription("Besoin d'aide ? Clique sur le bouton ci-dessous pour ouvrir un ticket privé avec le staff.")
            .setFooter("Cantale — Saison 1", null)
            .setTimestamp(Instant.now());

        StringSelectMenu menu = StringSelectMenu.create("ticket_open")
            .setPlaceholder("Choisis le motif du ticket")
            .addOption("Problème", "probleme")
            .addOption("Partenariat", "partenariat")
            .addOption("Plainte", "plainte")
            .addOption("Question royaume / claim", "pasdic")
            .addOption("Ticket d'or boutique Couronnes", "boutique-or")
            .build();

        panels.publish(channel, embed.build(), menu, ok -> hook.editOriginal(ok
                ? "Panneau mis à jour dans " + channel.getAsMention() : "Panneau indisponible.").queue());
    }

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        if (event.getGuild() == null || event.getGuild().getIdLong() != config.getGuildId()) return;
        if (!event.getName().equals("ticket")) return;

        String sub = event.getSubcommandName();
        if (sub == null) {
            event.reply("Usage : /ticket setup | /ticket close").setEphemeral(true).queue();
            return;
        }

        switch (sub) {
            case "setup" -> {
                if (!isStaff(event.getMember())) {
                    event.reply("❌ Réservé au staff.").setEphemeral(true).queue();
                    return;
                }
                TextChannel ch = event.getGuild().getTextChannelById(config.getSupportChannelId());
                if (ch == null) {
                    event.reply("❌ Salon support non configuré.").setEphemeral(true).queue();
                    return;
                }
                event.deferReply(true).queue(hook -> sendTicketPanel(ch, hook));
            }
            case "close" -> transition(event, false);
            case "prendre", "attente", "suivi" -> {
                if (!isStaff(event.getMember()) || !(event.getChannel() instanceof TextChannel ch)
                        || !isTicketChannel(ch) || (ch.getParentCategoryIdLong() != SUPPORT_CATEGORY_ID
                        && !(sub.equals("suivi") && ch.getParentCategoryIdLong() == CLOSED_CATEGORY_ID))) {
                    event.reply("Réservé au staff dans un ticket.").setEphemeral(true).queue();
                    return;
                }
                event.deferReply(true).queue(hook -> store.submit("suivi ticket", db -> {
                    if (!sub.equals("suivi")) history(ch,event,sub.equals("prendre") ? "Pris en charge" : "Attente joueur").append(db);
                    return SupportHistory.recent(db,ch.getGuild().getId(),ch.getId(),true);
                }, text -> hook.editOriginalEmbeds(new EmbedBuilder().setTitle("Suivi du ticket").setDescription(text).build()).queue(),
                        () -> hook.editOriginal("Suivi indisponible.").queue()));
            }
        }
    }

    @Override
    public void onButtonInteraction(@NotNull ButtonInteractionEvent event) {
        if (event.getGuild() == null || event.getGuild().getIdLong() != config.getGuildId()) return;
        switch (event.getComponentId()) {
            case "ticket_close" -> transition(event, false);
            case "ticket_reopen" -> transition(event, true);
            default -> { }
        }
    }

    @Override
    public void onStringSelectInteraction(@NotNull StringSelectInteractionEvent event) {
        if (!"ticket_open".equals(event.getComponentId()) || event.getGuild() == null
                || event.getGuild().getIdLong() != config.getGuildId() || event.getMember() == null) return;
        if (event.getChannel().getIdLong() != config.getSupportChannelId() || event.getValues().size() != 1) {
            event.reply("Utilise le panneau du salon support.").setEphemeral(true).queue();
            return;
        }
        String id = event.getMember().getId();
        exclusive(event, id, hook -> {
            Guild guild = event.getGuild();
            Member member = event.getMember();
            var existing = openTicket(guild, id);
            if (existing != null) {
                finish(hook, id, "Tu as déjà un ticket ouvert dans " + existing.getAsMention());
                return;
            }
            var category = guild.getCategoryById(SUPPORT_CATEGORY_ID);
            var staff = config.getStaffRoleIds().stream().map(guild::getRoleById)
                    .filter(role -> role != null && !role.isPublicRole()).toList();
            if (category == null || staff.isEmpty()) {
                finish(hook, id, "Support indisponible. Signale au staff que la catégorie ou les rôles manquent.");
                return;
            }
            String reason = event.getValues().getFirst();
            var action = guild.createTextChannel(buildTicketName(OPEN_STATUS, reason, member.getEffectiveName()))
                    .setParent(category).setTopic(TOPIC_PREFIX + id + ":" + reason)
                    .addPermissionOverride(guild.getPublicRole(), Set.of(), Set.of(Permission.VIEW_CHANNEL))
                    .addPermissionOverride(member, OPEN_PERMS, Set.of());
            for (Role role : staff) action.addPermissionOverride(role, OPEN_PERMS, Set.of());
            action.queue(ch -> {
                store.write("création ticket",history(ch,event,"Ouvert")::append);
                finish(hook, id, "Ticket créé dans " + ch.getAsMention());
                long pingRole = config.getModeratorPingRoleId();
                String ping = pingRole > 0 ? "<@&" + pingRole + "> " : "";
                ch.sendMessage(ping + member.getAsMention() + " · " + reason
                        + "\nDécris ton problème ici. Le staff te répondra dès que possible.")
                        .setActionRow(Button.danger("ticket_close", "Fermer le ticket")).queue();
                sendDm(member.getUser(), "Ton ticket a été créé dans " + ch.getAsMention());
            }, failure -> finish(hook, id, "Création impossible. Réessaie ou contacte le staff."));
        });
    }

    private TextChannel openTicket(Guild guild, String owner) {
        return guild.getTextChannels().stream().filter(this::isTicketChannel)
                .filter(ch -> owner.equals(extractOwnerIdFromTopic(ch.getTopic())))
                .filter(ch -> !isClosedTicketName(ch.getName())).findFirst().orElse(null);
    }

    static boolean authorized(boolean staff, String actor, String owner, boolean reopen) {
        return staff || (!reopen && actor != null && actor.equals(owner));
    }

    private void transition(IReplyCallback event, boolean reopen) {
        if (!(event.getChannel() instanceof TextChannel ch) || !isTicketChannel(ch)
                || ch.getParentCategoryIdLong() != (reopen ? CLOSED_CATEGORY_ID : SUPPORT_CATEGORY_ID)
                || isClosedTicketName(ch.getName()) != reopen) {
            event.reply("Ce ticket est indisponible ou a déjà changé d’état.").setEphemeral(true).queue();
            return;
        }
        String owner = extractOwnerIdFromTopic(ch.getTopic());
        if (!authorized(isStaff(event.getMember()), event.getUser().getId(), owner, reopen)) {
            event.reply("Tu ne peux pas effectuer cette action sur ce ticket.").setEphemeral(true).queue();
            return;
        }
        String key = owner == null ? "web:" + ch.getId() : owner;
        exclusive(event, key, hook -> {
            var guild = ch.getGuild();
            Category category = guild.getCategoryById(reopen ? SUPPORT_CATEGORY_ID : CLOSED_CATEGORY_ID);
            if (category == null || (reopen && owner != null && openTicket(guild, owner) != null)) {
                finish(hook, key, "Catégorie indisponible ou autre ticket déjà ouvert.");
                return;
            }
            String reason = extractReasonFromTopic(ch.getTopic());
            if (reason == null) reason = "autre";
            String name = resolveOwnerName(guild, owner, ch.getName(), reason);
            var update = ch.getManager().setName(buildTicketName(reopen ? OPEN_STATUS : CLOSED_STATUS, reason, name))
                    .setParent(category)
                    .putPermissionOverride(guild.getPublicRole(), Set.of(), Set.of(Permission.VIEW_CHANNEL));
            if (owner != null) {
                update.putMemberPermissionOverride(Long.parseLong(owner), reopen ? OPEN_PERMS : Set.of(),
                        reopen ? Set.of() : Set.of(Permission.VIEW_CHANNEL));
            }
            for (Long roleId : config.getStaffRoleIds()) {
                Role role = guild.getRoleById(roleId);
                if (role != null && !role.isPublicRole()) update.putPermissionOverride(role, OPEN_PERMS, Set.of());
            }
            update.queue(ok -> {
                String status = reopen ? "Ticket rouvert." : "Ticket fermé.";
                store.write("état ticket", history(ch,event,reopen ? "Rouvert" : "Résolu")::append);
                finish(hook, key, status);
                ch.sendMessage(status).setActionRow(reopen
                        ? Button.danger("ticket_close", "Fermer le ticket")
                        : Button.success("ticket_reopen", "Rouvrir le ticket")).queue();
                if (owner != null) dmOwner(guild, owner, status);
            }, failure -> finish(hook, key, "Impossible de modifier le ticket. Contacte le staff."));
        });
    }

    private SupportHistory.Entry history(TextChannel ch, IReplyCallback event, String state) {
        return new SupportHistory.Entry(event.getId(),ch.getGuild().getId(),ch.getId(),"TICKET",
                event.getUser().getId(),state,extractReasonFromTopic(ch.getTopic()),"Confirmé",System.currentTimeMillis());
    }

    private void exclusive(IReplyCallback event, String key, Consumer<InteractionHook> action) {
        String lease = "ticket/" + config.getGuildId() + "/" + key;
        event.deferReply(true).queue(hook -> store.submit("réservation ticket",
                db -> BotStore.reserve(db,lease,event.getId(),System.currentTimeMillis(),120000), owner -> {
            if (!owner) {
                hook.editOriginal("Demande déjà en cours. Consulte tes salons privés.").queue();
                return;
            }
            try { action.accept(hook); }
            catch (RuntimeException error) { finish(hook,key,"Action impossible. Vérifie les droits du bot."); }
        }, () -> hook.editOriginal("Support momentanément indisponible.").queue()));
    }

    private void finish(InteractionHook hook, String key, String result) {
        String lease = "ticket/" + config.getGuildId() + "/" + key;
        store.write("libération ticket",db -> BotStore.finish(db,lease,hook.getInteraction().getId(),"",
                System.currentTimeMillis()+3000));
        hook.editOriginal(result).queue();
    }

    /* ------------------------------ Helpers ------------------------------ */

    private boolean isTicketChannel(TextChannel ch) {
        if (ch == null) return false;
        String topic = ch.getTopic();
        return topic != null && topic.matches("ticket:(?:[0-9]{1,19}|web)(?::.*)?");
    }

    /** Statut fermé : préfixe Discord-safe "closed-" (+ legacy "[closed]" / "closed]"). */
    private static boolean isClosedTicketName(String name) {
        if (name == null || name.isBlank()) return false;
        String n = name.toLowerCase(Locale.ROOT).trim();
        return n.startsWith(CLOSED_STATUS + "-")
            || n.equals(CLOSED_STATUS)
            || n.startsWith("[" + CLOSED_STATUS + "]")
            || n.startsWith(CLOSED_STATUS + "]");
    }

    /**
     * Construit un nom de salon valide : "&lt;statut&gt;-&lt;raison&gt;-&lt;demandeur&gt;".
     * Toujours une réécriture complète — ne jamais concaténer sur un nom existant.
     */
    private static String buildTicketName(String status, String reason, String ownerName) {
        String name = sanitizeNamePart(status)
            + "-" + sanitizeNamePart(reason)
            + "-" + sanitizeNamePart(ownerName);
        name = name.replaceAll("-{2,}", "-").replaceAll("^-+|-+$", "");
        if (name.isEmpty()) name = status;
        return name.length() > MAX_NAME_LENGTH ? name.substring(0, MAX_NAME_LENGTH) : name;
    }

    /** Discord impose minuscules/chiffres/tirets dans les noms de salons. */
    private static String sanitizeNamePart(String value) {
        if (value == null) return "inconnu";
        String out = value.toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9-]+", "-")
            .replaceAll("-{2,}", "-")
            .replaceAll("^-+|-+$", "");
        return out.isEmpty() ? "inconnu" : out;
    }

    /** Extrait l'identifiant du propriétaire depuis le topic ("ticket:&lt;ownerId&gt;[:&lt;raison&gt;]"). */
    private String extractOwnerIdFromTopic(String topic) {
        if (topic == null || !topic.startsWith(TOPIC_PREFIX)) return null;
        String rest = topic.substring(TOPIC_PREFIX.length());
        int sep = rest.indexOf(':');
        String ownerId = sep >= 0 ? rest.substring(0, sep) : rest;
        return ownerId.isEmpty() || "web".equals(ownerId) ? null : ownerId;
    }

    /** Extrait la raison depuis le topic ("ticket:&lt;ownerId&gt;:&lt;raison&gt;"), null si absente. */
    private String extractReasonFromTopic(String topic) {
        if (topic == null || !topic.startsWith(TOPIC_PREFIX)) return null;
        String rest = topic.substring(TOPIC_PREFIX.length());
        int sep = rest.indexOf(':');
        if (sep < 0 || sep + 1 >= rest.length()) return null;
        return rest.substring(sep + 1);
    }

    /**
     * Pseudo du demandeur : membre Discord en priorité (stable), sinon extrait
     * proprement la queue du nom actuel (sans réinjecter d'anciens open/closed).
     */
    private String resolveOwnerName(Guild guild, String ownerId, String currentName, String reason) {
        if (ownerId != null) {
            try {
                Member owner = guild.getMemberById(ownerId);
                if (owner != null) return owner.getEffectiveName();
            } catch (Exception ignored) {}
        }
        String fromName = extractOwnerNameFromChannelName(currentName, reason);
        return fromName != null ? fromName : "membre";
    }

    /**
     * Retire tous les préfixes de statut (y compris empilés suite à l'ancien bug),
     * puis la raison, pour ne garder que le demandeur.
     */
    private String extractOwnerNameFromChannelName(String name, String reason) {
        if (name == null) return null;
        String n = name.toLowerCase(Locale.ROOT).trim();

        boolean stripped;
        do {
            stripped = false;
            for (String status : new String[]{OPEN_STATUS, CLOSED_STATUS}) {
                String bracket = "[" + status + "]";
                if (n.startsWith(bracket)) {
                    n = stripLeadingSeparators(n.substring(bracket.length()));
                    stripped = true;
                } else if (n.startsWith(status + "-")) {
                    n = stripLeadingSeparators(n.substring(status.length() + 1));
                    stripped = true;
                } else if (n.startsWith(status + "]")) {
                    n = stripLeadingSeparators(n.substring(status.length() + 1));
                    stripped = true;
                }
            }
        } while (stripped);

        String sanitizedReason = sanitizeNamePart(reason);
        if (!"inconnu".equals(sanitizedReason) && n.startsWith(sanitizedReason + "-")) {
            n = stripLeadingSeparators(n.substring(sanitizedReason.length() + 1));
        } else if (!"inconnu".equals(sanitizedReason) && n.startsWith(sanitizedReason)) {
            n = stripLeadingSeparators(n.substring(sanitizedReason.length()));
        }

        // Dernier filet : si des open/closed traînent encore au milieu, garder la dernière portion.
        int lastOpen = n.lastIndexOf("-" + OPEN_STATUS + "-");
        int lastClosed = n.lastIndexOf("-" + CLOSED_STATUS + "-");
        int cut = Math.max(lastOpen, lastClosed);
        if (cut >= 0) {
            String status = lastClosed > lastOpen ? CLOSED_STATUS : OPEN_STATUS;
            n = n.substring(cut + status.length() + 2);
            if (n.startsWith(sanitizedReason + "-")) {
                n = n.substring(sanitizedReason.length() + 1);
            }
        }

        n = n.replaceAll("-{2,}", "-").replaceAll("^-+|-+$", "");
        return n.isEmpty() ? null : n;
    }

    private static String stripLeadingSeparators(String s) {
        int i = 0;
        while (i < s.length() && (s.charAt(i) == '-' || s.charAt(i) == ' ' || s.charAt(i) == ']')) i++;
        return s.substring(i);
    }

    private void resolveOwnerMember(Guild guild, String ownerId, Consumer<Member> callback) {
        if (guild == null || ownerId == null || callback == null) return;
        try {
            Member cached = guild.getMemberById(ownerId);
            if (cached != null) {
                callback.accept(cached);
                return;
            }
            guild.retrieveMemberById(ownerId).queue(callback, err -> callback.accept(null));
        } catch (Exception e) {
            callback.accept(null);
        }
    }

    private void dmOwner(Guild guild, String ownerId, String message) {
        resolveOwnerMember(guild, ownerId, owner -> {
            if (owner != null) {
                sendDm(owner.getUser(), message);
                return;
            }
            try {
                guild.getJDA().retrieveUserById(ownerId).queue(user -> sendDm(user, message), err -> {});
            } catch (Exception ignored) {}
        });
    }

    private void sendDm(User user, String message) {
        if (user == null || message == null) return;
        try {
            user.openPrivateChannel()
                .flatMap(pc -> pc.sendMessage(message))
                .queue(null, ignored -> {});
        } catch (Exception ignored) {}
    }

    private boolean isStaff(Member member) {
        if (member == null) return false;
        for (Long id : config.getStaffRoleIds()) {
            if (member.getRoles().stream().anyMatch(r -> r.getIdLong() == id)) return true;
        }
        return false;
    }
}
