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

    public void events(String title, String description) {
        send(eventsChannel(), Color.CYAN, title, description);
    }

    public void wars(String title, String description) {
        send(eventsChannel(), Color.RED, title, description);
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
        send(channel, Color.ORANGE, title, description);
    }

    public void sanctions(String title, String description) {
        DiscordBot bot = plugin.getDiscordBot();
        long channel = bot != null && bot.getConfig() != null ? bot.getConfig().getModLogsChannelId() : 0L;
        send(channel, Color.DARK_GRAY, title, description);
    }

    public void season(String title, String description) {
        send(eventsChannel(), Color.MAGENTA, title, description);
    }

    private long eventsChannel() {
        DiscordBot bot = plugin.getDiscordBot();
        if (bot == null || bot.getConfig() == null) {
            return 0L;
        }
        return bot.getConfig().getEventsChannelId();
    }

    private void send(long channel, Color color, String title, String description) {
        DiscordBot bot = plugin.getDiscordBot();
        if (bot == null || !bot.isConnected() || channel == 0L) {
            return;
        }
        bot.sendEmbedToChannel(channel, color, title, description);
    }
}
