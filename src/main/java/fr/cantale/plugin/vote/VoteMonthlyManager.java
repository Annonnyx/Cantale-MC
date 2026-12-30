package fr.cantale.plugin.vote;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.sql.SQLException;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

/** Classement mensuel UTC. Les gagnants absents récupèrent leur prix à leur connexion. */
public final class VoteMonthlyManager {

    private VoteMonthlyManager() {}

    public static void start(CantalePlugin plugin) {
        if (!plugin.getConfig().getBoolean("vote.monthly-leaderboard.enabled", true)) return;
        int limit = Math.max(0, plugin.getConfig().getInt("vote.monthly-leaderboard.top-reward-count", 3));
        new BukkitRunnable() {
            private YearMonth settled;

            @Override
            public void run() {
                YearMonth month = YearMonth.now(ZoneOffset.UTC).minusMonths(1);
                if (month.equals(settled)) return;
                var database = plugin.getDatabaseManager();
                try (var conn = database.getConnection()) {
                    if (conn == null) return;
                    VoteRepository.settleMonth(conn, database.isSQLite(), month, limit);
                    settled = month;
                } catch (SQLException e) {
                    plugin.getLogger().warning("[Vote] Classement mensuel différé : " + e.getMessage());
                    return;
                }
                Bukkit.getScheduler().runTask(plugin, () ->
                        Bukkit.getOnlinePlayers().forEach(player -> deliver(plugin, player)));
            }
        }.runTaskTimerAsynchronously(plugin, 20L, 1200L);
    }

    static void deliver(CantalePlugin plugin, Player player) {
        if (!plugin.getConfig().getBoolean("vote.monthly-leaderboard.enabled", true)) return;
        var uuid = player.getUniqueId();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<VoteRepository.Prize> prizes;
            try (var conn = plugin.getDatabaseManager().getConnection()) {
                if (conn == null) return;
                prizes = VoteRepository.pendingPrizes(conn, uuid);
            } catch (SQLException e) {
                plugin.getLogger().warning("[Vote] Prix mensuels indisponibles : " + e.getMessage());
                return;
            }
            if (prizes.isEmpty()) return;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                for (var prize : prizes) {
                    String path = "vote.monthly-leaderboard.rewards." + prize.position();
                    var config = plugin.getConfig().getConfigurationSection(path);
                    if (config == null) continue;
                    try (var conn = plugin.getDatabaseManager().getConnection()) {
                        if (conn == null || !VoteRepository.claimPrize(conn, uuid, prize)) continue;
                    } catch (SQLException e) {
                        plugin.getLogger().warning("[Vote] Prix mensuel non réservé : " + e.getMessage());
                        continue;
                    }
                    String command = config.getString("reward-command", "");
                    if (!command.isBlank()) VoteRewardManager.runRewardCommand(command, player.getName());
                    String message = config.getString("message", "&e%player% termine au rang %rank% du mois !");
                    Bukkit.broadcastMessage(ChatColor.translateAlternateColorCodes('&',
                            message.replace("%player%", player.getName()).replace("%rank%", String.valueOf(prize.position()))));
                }
            });
        });
    }
}
