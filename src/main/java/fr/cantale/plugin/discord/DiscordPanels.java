package fr.cantale.plugin.discord;

import java.util.UUID;
import java.util.function.Consumer;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.ActionComponent;
import net.dv8tion.jda.api.requests.ErrorResponse;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;

/** Réutilise les panneaux par identifiant de message et adopte les anciens boutons du bot. */
public final class DiscordPanels {
    private final BotStore store;
    public DiscordPanels(BotStore store) { this.store = store; }

    public void publish(TextChannel channel, MessageEmbed embed, ActionComponent item, Consumer<Boolean> result) {
        if (channel == null || !channel.canTalk()) { result.accept(false); return; }
        String key = "panel/" + channel.getId() + "/" + item.getId();
        String token = UUID.randomUUID().toString();
        store.submit(key, db -> BotStore.reserve(db,key,token,System.currentTimeMillis(),120000)
                ? BotStore.read(db,key) : null, id -> {
            if (id == null) { result.accept(false); return; }
            Consumer<Message> saved = msg -> store.submit(key, db -> BotStore.finish(db,key,token,msg.getId(),0),
                    result, () -> result.accept(false));
            Consumer<Throwable> failed = error -> result.accept(false);
            Consumer<Message> edit = msg -> {
                if (!msg.getAuthor().equals(channel.getJDA().getSelfUser())) { result.accept(false); return; }
                msg.editMessageEmbeds(embed).setComponents(ActionRow.of(item)).queue(saved,failed);
            };
            Runnable recover = () -> channel.getHistory().retrievePast(100).queue(messages -> messages.stream()
                    .filter(m -> m.getAuthor().equals(channel.getJDA().getSelfUser()))
                    .filter(m -> m.getActionRows().stream().flatMap(row -> row.getComponents().stream())
                            .anyMatch(component -> component instanceof ActionComponent a && item.getId().equals(a.getId())))
                    .findFirst().ifPresentOrElse(edit, () -> channel.sendMessageEmbeds(embed)
                            .setActionRow(item).queue(saved, failed)), failed);
            if (id.isEmpty()) recover.run();
            else channel.retrieveMessageById(id).queue(edit, error -> {
                if (error instanceof ErrorResponseException e && e.getErrorResponse() == ErrorResponse.UNKNOWN_MESSAGE)
                    recover.run();
                else failed.accept(error);
            });
        }, () -> result.accept(false));
    }
}
