package fr.cantale.plugin.discord.commands;

import fr.cantale.plugin.discord.*;
import java.util.concurrent.TimeUnit;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionHook;
import net.dv8tion.jda.api.requests.RestAction;

final class ModerationCommands {
    private final BotStore store;
    private final DiscordConfig config;
    private final BotControls controls;
    ModerationCommands(DiscordBot bot) { store=bot.store(); config=bot.getConfig(); controls=bot.controls(); }

    void handle(SlashCommandInteractionEvent event, Member staff) {
        var option = event.getOption("utilisateur");
        var target = option.getAsUser();
        Member member = option.getAsMember();
        String guild = staff.getGuild().getId();
        if (event.getName().equals("infractions")) {
            event.deferReply(true).queue(hook -> store.submit("historique",
                    db -> SupportHistory.recent(db,guild,target.getId(),false),
                    history -> hook.editOriginalEmbeds(new EmbedBuilder().setTitle("Historique · " + target.getName())
                            .setDescription(history).build()).queue(),
                    () -> hook.editOriginal("Historique inaccessible.").queue()));
            return;
        }
        if (staff.getId().equals(target.getId()) || (member != null && !staff.canInteract(member))
                || (member == null && !event.getName().equals("ban"))) {
            event.reply("Membre absent ou hors de ta portée.").setEphemeral(true).queue();
            return;
        }
        String reason = event.getOption("raison").getAsString();
        int minutes = event.getOption("durée") == null ? 0 : event.getOption("durée").getAsInt();
        if (event.getName().equals("mute") && (minutes < 1 || minutes > 40320)) {
            event.reply("Durée attendue entre 1 et 40 320 minutes.").setEphemeral(true).queue();
            return;
        }
        int purge = event.getOption("jours") == null ? 0 : Math.clamp(event.getOption("jours").getAsInt(),0,7);
        String action = event.getName() + (minutes > 0 ? " " + minutes + " min" : "");
        var record = new SupportHistory.Entry(event.getId(),guild,target.getId(),"DISCORD",staff.getId(),
                action,reason,"En attente",System.currentTimeMillis());
        event.deferReply(true).queue(hook -> store.submit("mesure", record::append, created -> {
            if (!created) { hook.editOriginal("Demande déjà enregistrée.").queue(); return; }
            try {
                RestAction<?> request = switch (event.getName()) {
                    case "warn" -> target.openPrivateChannel().flatMap(ch -> ch.sendMessage("Avertissement Cantale · " + reason));
                    case "mute" -> member.timeoutFor(minutes,TimeUnit.MINUTES).reason(reason);
                    case "kick" -> member.kick().reason(reason);
                    case "ban" -> staff.getGuild().ban(target,purge,TimeUnit.DAYS).reason(reason);
                    default -> throw new IllegalArgumentException();
                };
                request.queue(ok -> finish(hook,staff,record,true), error -> finish(hook,staff,record,false));
            } catch (RuntimeException error) { finish(hook,staff,record,false); }
        }, () -> hook.editOriginal("Enregistrement impossible. Aucune action lancée.").queue()));
    }

    private void finish(InteractionHook hook, Member staff, SupportHistory.Entry record, boolean ok) {
        String result = ok ? "Confirmé" : record.action().equals("warn") ? "MP non remis" : "Non confirmé";
        store.submit("résultat", db -> {
            SupportHistory.result(db,record.id(),record.action(),result);
            return result;
        }, saved -> hook.editOriginal(record.action() + " · " + saved).queue(),
           () -> hook.editOriginal(result + " · historique à vérifier.").queue());
        var logs = staff.getGuild().getTextChannelById(config.getModLogsChannelId());
        if (controls.state().on("logs") && DiscordChannels.staffOnly(logs, config))
            logs.sendMessage("Discord · " + record.action() + " · " + result + " · <@" + record.subject()
                    + "> · par " + staff.getAsMention() + " · " + record.reason().substring(0,Math.min(500,record.reason().length())))
                    .setAllowedMentions(java.util.Set.of()).queue();
    }
}
