package fr.cantale.plugin.discord;

import fr.cantale.plugin.CantalePlugin;

import java.awt.Color;

/**
 * Relais Discord S1 : guerres, wanted, events, sanctions, VoteParty, saison.
 */
public final class DiscordRelay {

    private final CantalePlugin plugin;

    public DiscordRelay(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public void goldTicket(String name, java.util.function.Consumer<Boolean> result) {
        staffRequest("Ticket d’or boutique Couronnes demandé par " + name, result);
    }

    public void staffRequest(String summary, java.util.function.Consumer<Boolean> result) {
        var bot = plugin.getDiscordBot();
        if (bot == null) result.accept(false);
        else bot.staffRequest(summary, result);
    }

    public void events(String title, String description) {
        send("events", eventsChannel(), Color.CYAN, title, description);
    }

    public void wars(String title, String description) {
        wars(Color.RED,title,description);
    }

    public void wars(Color color,String title,String description) {
        DiscordBot bot = plugin.getDiscordBot();
        send("war", bot == null ? 0 : bot.getConfig().getMcFactionsChannelId(), color, title, description);
    }

    public void wanted(String title, String description) {
        DiscordBot bot = plugin.getDiscordBot();
        long channel = 0L;
        if (bot != null && bot.getConfig() != null) {
            channel = bot.getConfig().getMcDeathsChannelId();
            if (channel == 0L) {
                channel = bot.getConfig().getEventsChannelId();
            }
        }
        send("wanted", channel, Color.ORANGE, title, description);
    }

    public void sanctions(String title, String description) {
        DiscordBot bot = plugin.getDiscordBot();
        long channel = bot != null && bot.getConfig() != null ? bot.getConfig().getModLogsChannelId() : 0L;
        send("sanction", channel, Color.DARK_GRAY, title, description);
    }

    public void season(String title, String description) {
        send("season", eventsChannel(), Color.MAGENTA, title, description);
    }

    private long eventsChannel() {
        DiscordBot bot = plugin.getDiscordBot();
        if (bot == null || bot.getConfig() == null) {
            return 0L;
        }
        return bot.getConfig().getEventsChannelId();
    }

    private void send(String kind, long channel, Color color, String title, String description) {
        DiscordBot bot = plugin.getDiscordBot();
        if (bot == null || !bot.getConfig().isEnabled() || channel <= 0) {
            plugin.getLogger().warning("[Discord] Destination indisponible · " + kind);
            return;
        }
        long now = System.currentTimeMillis();
        bot.store().submit("notification " + kind, db -> DiscordOutbox.enqueue(db,bot.getConfig().getGuildId(),
                channel,kind,color.getRGB(),strip(title),strip(description),now),
                added -> plugin.getLogger().fine("[Discord] " + kind + (added ? " en attente" : " déjà enregistré")),
                () -> plugin.getLogger().warning("[Discord] Notification non enregistrée · " + kind));
    }

    private static String strip(String text) {
        return text == null ? "" : text.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
    }
}
