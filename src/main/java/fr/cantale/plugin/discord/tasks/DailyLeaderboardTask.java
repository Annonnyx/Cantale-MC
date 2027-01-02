package fr.cantale.plugin.discord.tasks;

import fr.cantale.plugin.discord.host.DiscordHost;
import fr.cantale.plugin.discord.DiscordBot;
import fr.cantale.plugin.discord.DiscordConfig;
import fr.cantale.plugin.util.PublicRankingExclusions;
import net.dv8tion.jda.api.EmbedBuilder;

import java.awt.Color;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Envoie les leaderboards quotidiens à 18h dans les salons Discord dédiés.
 */
public class DailyLeaderboardTask implements Runnable {

    private final DiscordHost plugin;
    private final DiscordBot discordBot;

    public DailyLeaderboardTask(DiscordHost plugin, DiscordBot discordBot) {
        this.plugin = plugin;
        this.discordBot = discordBot;
    }

    public void schedule() {
        plugin.runTimerAsync(this, 200, 1200);
    }

    public static String publicationDay(java.time.Instant instant) {
        var local = instant.atZone(ZoneId.of("Europe/Paris"));
        return local.getHour() == 18 ? local.toLocalDate().toString() : null;
    }

    @Override public void run() {
        var now = java.time.Instant.now();
        String day = publicationDay(now);
        if (day == null || !discordBot.isConnected()) return;
        try (var db = plugin.getDatabaseManager().getConnection()) {
            if (!fr.cantale.plugin.discord.BotStore.reserve(db,
                    "leaderboards/" + discordBot.getConfig().getGuildId() + "/" + day,
                    java.util.UUID.randomUUID().toString(),now.toEpochMilli(),86_400_000)) return;
        } catch (java.sql.SQLException e) {
            plugin.getLogger().warning("[Discord] Réservation des classements indisponible.");
            return;
        }
        DiscordConfig config = discordBot.getConfig();
        if (config == null) return;

        sendKillsLeaderboard(config.getLbKillsChannelId());
        sendMoneyLeaderboard(config.getLbMoneyChannelId());
        sendWantedLeaderboard(config.getLbWantedChannelId());
        sendKingdomBoard(config.getLbFactionsChannelId(),
                fr.cantale.plugin.discord.host.DiscordHost.Board.PVP, "PvP");
        sendKingdomBoard(config.getLbFactionsChannelId(),
                fr.cantale.plugin.discord.host.DiscordHost.Board.BUILD, "Build");
        sendKingdomBoard(config.getLbFactionsChannelId(),
                fr.cantale.plugin.discord.host.DiscordHost.Board.ECO, "Économie");
        sendKingdomBoard(config.getLbFactionsChannelId(),
                fr.cantale.plugin.discord.host.DiscordHost.Board.EVENTS, "Events");
        sendChatReactionsLeaderboard(config.getLbChatReactionsChannelId());
    }

    private void publish(long channelId, EmbedBuilder embed) {
        var channel = discordBot.getJda().getTextChannelById(channelId);
        if (channel == null || !channel.canTalk()) {
            plugin.getLogger().warning("[Discord] Classement indisponible dans " + channelId);
            return;
        }
        channel.sendMessageEmbeds(embed.build()).queue(ok -> {}, error ->
                plugin.getLogger().warning("[Discord] Publication du classement refusée dans " + channelId));
    }

    private void sendKillsLeaderboard(long channelId) {
        if (channelId == 0L) return;
        List<Entry> top = queryTop("SELECT username, kills AS value FROM players"
                + PublicRankingExclusions.whereExclude("username", "uuid")
                + " ORDER BY kills DESC LIMIT 10");
        EmbedBuilder embed = new EmbedBuilder()
            .setColor(Color.RED)
            .setTitle("🏆 Leaderboard — Kills")
            .setDescription(formatTop(top, "kills"))
            .setTimestamp(java.time.Instant.now());
        publish(channelId,embed);
    }

    private void sendMoneyLeaderboard(long channelId) {
        if (channelId == 0L) return;
        List<Entry> top = queryTop("SELECT username, balance AS value FROM " + fr.cantale.plugin.database.WealthPrivacy.PUBLIC_PLAYERS
                + PublicRankingExclusions.whereExclude("username", "uuid")
                + " ORDER BY balance DESC LIMIT 10");
        EmbedBuilder embed = new EmbedBuilder()
            .setColor(Color.GREEN)
            .setTitle("🏆 Leaderboard — Cantox")
            .setDescription(formatTop(top, "Cantox"))
            .setTimestamp(java.time.Instant.now());
        publish(channelId,embed);
    }

    private void sendWantedLeaderboard(long channelId) {
        if (channelId == 0L) return;
        List<Entry> top = queryTop("SELECT target_name AS username, reward AS value FROM wanted WHERE active = 1 AND " + PublicRankingExclusions.sqlExclude("target_name",null) + " ORDER BY reward DESC LIMIT 10");
        EmbedBuilder embed = new EmbedBuilder()
            .setColor(Color.ORANGE)
            .setTitle("🏆 Leaderboard — Wanted (Primes actives)")
            .setDescription(formatTop(top, "Cantox"))
            .setTimestamp(java.time.Instant.now());
        publish(channelId,embed);
    }

    private void sendKingdomBoard(long channelId,
                                  fr.cantale.plugin.discord.host.DiscordHost.Board board,
                                  String label) {
        if (channelId == 0L) return;
        List<Entry> top = new ArrayList<>();
        for (var entry : plugin.kingdomTop(board.name(), 10)) {
            top.add(new Entry(top.size()+1, entry.name(), entry.score()));
        }
        EmbedBuilder embed = new EmbedBuilder()
            .setColor(Color.CYAN)
            .setTitle("🏆 Leaderboard — Royaumes (" + label + ")")
            .setDescription(formatTop(top, label))
            .setTimestamp(java.time.Instant.now());
        publish(channelId,embed);
    }

    private void sendChatReactionsLeaderboard(long channelId) {
        if (channelId == 0L) return;
        List<Entry> top = queryTop("SELECT username, chat_reactions AS value FROM players"
                + PublicRankingExclusions.whereExclude("username", "uuid")
                + " ORDER BY chat_reactions DESC LIMIT 10");
        EmbedBuilder embed = new EmbedBuilder()
            .setColor(Color.MAGENTA)
            .setTitle("🏆 Leaderboard — Réactions Chat")
            .setDescription(formatTop(top, "victoires"))
            .setTimestamp(java.time.Instant.now());
        publish(channelId,embed);
    }

    private List<Entry> queryTop(String sql) {
        List<Entry> list = new ArrayList<>();
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            int rank = 1;
            while (rs.next()) {
                list.add(new Entry(rank++, rs.getString("username"), rs.getDouble("value")));
            }
        } catch (Exception e) {
            plugin.getLogger().warning("[Leaderboard] Erreur requete: " + e.getMessage());
        }
        return list;
    }

    private String formatTop(List<Entry> top, String unit) {
        if (top.isEmpty()) return "Aucune donnée.";
        StringBuilder sb = new StringBuilder();
        String[] medals = {"🥇", "🥈", "🥉"};
        for (Entry e : top) {
            String prefix = e.rank <= 3 ? medals[e.rank - 1] : "**#" + e.rank + "**";
            sb.append(prefix).append(" ").append(e.name).append(" — ").append(String.format("%.0f", e.value)).append(" ").append(unit).append("\n");
        }
        return sb.toString();
    }

    private record Entry(int rank, String name, double value) {}
}
