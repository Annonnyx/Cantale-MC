package fr.cantale.plugin.discord.listeners;

import fr.cantale.plugin.discord.*;
import fr.cantale.plugin.discord.BotControls.*;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.interactions.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.interactions.components.text.*;
import net.dv8tion.jda.api.interactions.modals.Modal;
import java.util.*;

/** Une seule sélection ouvre le formulaire prérempli. Chaque édition vérifie les droits et la révision. */
public final class ModConfigPanelListener extends ListenerAdapter {
    private static final Set<Long> ROLES = Set.of(1504907451789475991L,1504907619851047003L,1504907542554349618L);
    private final DiscordBot bot;
    public ModConfigPanelListener(DiscordBot bot) { this.bot = bot; }

    private boolean allowed(Member m, boolean adminOnly) {
        if (m == null || m.getGuild().getIdLong()!=bot.getConfig().getGuildId()) return false;
        return m.hasPermission(Permission.ADMINISTRATOR) || (!adminOnly && m.hasPermission(Permission.MODERATE_MEMBERS)
                && m.getRoles().stream().anyMatch(role -> ROLES.contains(role.getIdLong())));
    }

    private static boolean adminOnly(Section section) {
        return section == Section.BUMP || section == Section.MODULES || section == Section.TRAP;
    }

    public static Modal form(Section section, State state, String user) {
        var modal = Modal.create("mcfg:" + section + ":" + state.version() + ":" + user, section.title);
        for (var f : section.fields) {
            var field = TextInput.create(f.key(), f.label(), f.max()==0 ? TextInputStyle.PARAGRAPH : TextInputStyle.SHORT)
                    .setRequired(f.max()!=0).setMaxLength(f.max()==0 ? 3500 : 10);
            String current = state.display(f);
            if (!current.isBlank()) field.setValue(current);
            modal.addActionRow(field.build());
        }
        return modal.build();
    }

    private StringSelectMenu menu(Member member) {
        var select = StringSelectMenu.create("mcfg-menu:" + member.getId()).setPlaceholder("Choisir un réglage");
        for (Section s : Section.values()) if (allowed(member, adminOnly(s))) select.addOption(s.title,s.name());
        return select.build();
    }

    public void openPanel(SlashCommandInteractionEvent event) {
        Member member = event.getMember();
        if (!allowed(member,false)) { denied(event); return; }
        var state = bot.controls().state();
        String panel = "**Modération Cantale** · " + (state.on("filters") ? "active" : "suspendue")
                + "\nRaid " + state.display(Section.RAID.fields.getFirst())
                + " · Mentions " + state.display(Section.PING.fields.getFirst())
                + " · Majuscules " + state.display(Section.CAPS.fields.getFirst())
                + "\nAnti-spam · " + List.of("arrêt","observation","filtrage").get(state.number("spam"))
                + " · Rappel bump " + state.display(Section.BUMP.fields.getFirst())
                + "\nSeuils sur 24 h · avertissement " + state.number("warn") + " · timeout " + state.number("mute")
                + " · expulsion " + state.number("kick") + " · ban " + state.number("ban")
                + "\nChoisis une rubrique. Les valeurs actuelles sont préremplies.";
        event.reply(panel).setEphemeral(true).addActionRow(menu(member)).queue();
    }

    public void diagnose(SlashCommandInteractionEvent event) {
        if (!allowed(event.getMember(),true)) { denied(event); return; }
        event.deferReply(true).queue(hook -> bot.store().submit("diagnostic",db -> {
            State state=bot.controls().refresh(db);
            int pending=0, stalled=0;
            try (var query=db.prepareStatement("""
                    SELECT COUNT(*), SUM(CASE WHEN attempts>=6 THEN 1 ELSE 0 END) FROM bot_outbox
                    WHERE guild_id=? AND delivered=0 AND expires_ms>?
                    """)) {
                query.setLong(1,bot.getConfig().getGuildId());
                query.setLong(2,System.currentTimeMillis());
                try (var rs=query.executeQuery()) { if(rs.next()) { pending=rs.getInt(1); stalled=rs.getInt(2); } }
            }
            var intents=event.getJDA().getGatewayIntents();
            var content=intents.contains(net.dv8tion.jda.api.requests.GatewayIntent.MESSAGE_CONTENT);
            var members=intents.contains(net.dv8tion.jda.api.requests.GatewayIntent.GUILD_MEMBERS);
            StringBuilder output=new StringBuilder("**Cantale S1 · lot 9** · JDA " + event.getJDA().getStatus()
                    + " · SQL OK · révision " + state.version().substring(0,Math.min(8,state.version().length())));
            if (!content) output.append("\nContenu inaccessible · FAQ auto, compteur et lecture du chat indisponibles.");
            if (!members) output.append("\nArrivées indisponibles · vérifier GUILD_MEMBERS.");
            for (var field:Section.MODULES.fields) output.append("\n").append(field.label()).append(" · ").append(state.display(field));
            return output + "\nRappel bump · " + state.display(Section.BUMP.fields.getFirst())
                    + "\nAnnonces en attente · " + pending + " dont " + stalled + " sans nouvelle tentative.";
        }, text -> hook.editOriginal(text).queue(), () -> hook.editOriginal("JDA connecté · base ou file indisponible.").queue()));
    }

    public void bump(SlashCommandInteractionEvent event) {
        if (!allowed(event.getMember(),true)) { denied(event); return; }
        var option = event.getOption("actif");
        var before = bot.controls().state();
        if (option == null) {
            long id = fr.cantale.plugin.discord.tasks.BumpReminderTask.BUMP_CHANNEL_ID;
            var channel=event.getGuild().getTextChannelById(id);
            String location=channel==null ? "Salon introuvable" : channel.getAsMention() + (channel.canTalk() ? "" : " · envoi interdit");
            event.reply("Rappel de bump " + (before.on("bump") ? "activé" : "désactivé") + " · " + location
                    + " · toutes les 2 h 01 · mention @here " + (before.on("here") ? "active" : "inactive"))
                    .setAllowedMentions(Set.of()).setEphemeral(true).queue();
            return;
        }
        boolean active = option.getAsBoolean();
        save(event,before,before.edit(Section.BUMP,Map.of("bump",active ? "1" : "0")),
                active ? "Rappel de bump activé." : "Rappel de bump désactivé.");
    }

    @Override public void onStringSelectInteraction(StringSelectInteractionEvent event) {
        if (!event.getComponentId().startsWith("mcfg-menu:")) return;
        Section s = Section.valueOf(event.getValues().getFirst());
        if (!allowed(event.getMember(),adminOnly(s)) || !event.getComponentId().equals("mcfg-menu:"+event.getUser().getId())) {
            denied(event); return;
        }
        event.replyModal(form(s,bot.controls().state(),event.getUser().getId())).queue();
    }

    @Override public void onModalInteraction(ModalInteractionEvent event) {
        if (!event.getModalId().startsWith("mcfg:")) return;
        var parts = event.getModalId().split(":");
        Section section = Section.valueOf(parts[1]);
        if (!allowed(event.getMember(),adminOnly(section)) || !parts[3].equals(event.getUser().getId())) {
            denied(event); return;
        }
        State before = bot.controls().state();
        if (!parts[2].equals(before.version())) {
            event.reply("Réglages modifiés entre-temps. Rouvre la rubrique.").setEphemeral(true).queue();
            return;
        }
        var changes = new HashMap<String,String>();
        event.getValues().forEach(value -> changes.put(value.getId(),value.getAsString()));
        try {
            save(event,before,before.edit(section,changes),section.title + " · enregistré.");
        } catch (IllegalArgumentException ex) {
            event.reply(ex.getMessage()).setEphemeral(true).queue();
        }
    }

    private void save(IReplyCallback event, State before, State next, String ok) {
        event.deferReply(true).queue(hook -> bot.store().submit("réglages",
                db -> bot.controls().save(db,before,next),
                saved -> hook.editOriginal(saved ? ok : "Modification concurrente. Rouvre le panneau.").queue(),
                () -> hook.editOriginal("Enregistrement non confirmé. Vérifie les réglages.").queue()));
    }

    private void denied(IReplyCallback event) {
        event.reply("Réservé aux responsables autorisés de cette guilde.").setEphemeral(true).queue();
    }
}
