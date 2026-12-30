package fr.cantale.plugin.discord.host;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.discord.DiscordBot;
import fr.cantale.plugin.discord.DiscordLinkService;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.leaderboard.KingdomRankingManager;
import fr.cantale.plugin.rank.PlayerRank;
import org.bukkit.Bukkit;
import java.util.*;

public record PaperDiscordHost(CantalePlugin plugin) implements DiscordHost, DiscordDatabase, DiscordFactionDirectory {
    public java.util.logging.Logger getLogger() { return plugin.getLogger(); }
    public java.io.File getDataFolder() { return plugin.getDataFolder(); }
    public DiscordBot getDiscordBot() { return plugin.getDiscordBot(); }
    public DiscordLinkService getDiscordLinkService() { return plugin.getDiscordLinkService(); }
    public DiscordDatabase getDatabaseManager() { return this; }
    public java.sql.Connection getConnection() { return plugin.getDatabaseManager().getConnection(); }
    public boolean isSQLite() { return plugin.getDatabaseManager().isSQLite(); }
    public DiscordFactionDirectory getFactionManager() { return this; }
    public static DiscordFaction snapshot(Faction f) {
        return f == null ? null : new DiscordFaction(f.getId(), f.getName(), f.getDiscordRoleId(), f.getMembers(), f::setDiscordRoleId);
    }
    public DiscordFaction getPlayerFaction(UUID id) {
        return plugin.getFactionManager() == null ? null : snapshot(plugin.getFactionManager().getPlayerFaction(id));
    }
    public Collection<DiscordFaction> getAllFactions() {
        return plugin.getFactionManager() == null ? List.of() :
                plugin.getFactionManager().getAllFactions().stream().map(PaperDiscordHost::snapshot).toList();
    }
    public void runSync(Runnable task) { Bukkit.getScheduler().runTask(plugin, task); }
    public void runAsync(Runnable task) { Bukkit.getScheduler().runTaskAsynchronously(plugin, task); }
    public DiscordCancellable runTimerAsync(Runnable task, long delay, long period) {
        return Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, delay, period)::cancel;
    }
    public void runTimerSync(Runnable task, long delay, long period) {
        Bukkit.getScheduler().runTaskTimer(plugin, task, delay, period);
    }
    public boolean embedded() { return true; }
    public boolean sharedRelay() { return plugin.getConfigManager().isVelocityEnabled(); }
    public boolean isPaperOnline() { return plugin.isEnabled(); }
    public int getOnlinePlayerCount() { return Bukkit.getOnlinePlayers().size(); }
    public int getMaxPlayers() { return Bukkit.getMaxPlayers(); }
    public double getTps() { return plugin.getServerOptimizer().getTPS(); }
    public String getMinecraftVersion() { return Bukkit.getBukkitVersion().split("-")[0]; }
    public boolean isOptimizerEnabled() { return plugin.getServerOptimizer().isEnabled(); }
    public void broadcastMinecraft(String text) { Bukkit.broadcastMessage(text); }
    public void archiveChat(String name, String message) {
        fr.cantale.plugin.web.WebChatLog.append(plugin, "discord", null, name, message);
    }
    public boolean sendToOnlinePlayer(String name, String text) {
        var player = Bukkit.getPlayerExact(name);
        if (player == null) return false;
        player.sendMessage(text);
        return true;
    }
    public boolean notifyOnlinePlayer(UUID id, String text) {
        var player = Bukkit.getPlayer(id);
        if (player == null) return false;
        player.sendMessage(text);
        return true;
    }
    public void shutdownMinecraft() { Bukkit.shutdown(); }
    public boolean isLivesGameplayEnabled() { return plugin.getConfigManager().isLivesGameplayEnabled(); }
    public PlayerRank perkRank(UUID id) {
        return plugin.getSubscriptionManager() == null ? PlayerRank.NONE : plugin.getSubscriptionManager().perkRank(id);
    }
    public List<KingdomTopEntry> kingdomTop(String board, int limit) {
        var manager = plugin.getKingdomRankingManager();
        if (manager == null) return List.of();
        return manager.top(KingdomRankingManager.Board.valueOf(board), limit).stream()
                .map(e -> new KingdomTopEntry(e.name(), e.score())).toList();
    }
    public String privateMessage(String name, UUID id, String sender, String message, String discordId) {
        var player = id == null ? Bukkit.getPlayerExact(name) : Bukkit.getPlayer(id);
        if (player == null || !player.isOnline()) return "Le joueur est hors ligne.";
        sendPrivate(player, sender, message, discordId);
        return "Message envoyé à **" + player.getName() + "** en jeu.";
    }
    private void sendPrivate(org.bukkit.entity.Player player, String sender, String message, String discordId) {
        var line = net.kyori.adventure.text.Component.text("[Discord] ", net.kyori.adventure.text.format.NamedTextColor.BLUE)
                .append(net.kyori.adventure.text.Component.text(sender + " → Vous · ", net.kyori.adventure.text.format.NamedTextColor.GOLD))
                .append(net.kyori.adventure.text.Component.text(message.replaceAll("[\\p{Cntrl}]+", " "),
                        net.kyori.adventure.text.format.NamedTextColor.WHITE));
        player.sendMessage(line);
        var key = plugin.getDiscordBot().replies().issue(player.getUniqueId(), discordId);
        player.sendMessage(net.kyori.adventure.text.Component.text("Répondre en privé (10 min)")
                .clickEvent(net.kyori.adventure.text.event.ClickEvent.suggestCommand("/discord reply " + key + " ")));
        player.sendMessage("§7/discord reply " + key + " <message>");
    }
}
