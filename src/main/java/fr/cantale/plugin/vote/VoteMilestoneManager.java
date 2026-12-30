package fr.cantale.plugin.vote;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.*;

/**
 * Gère les paliers de votes individuels (milestones) : 10, 50, 100 votes, etc.
 * Chaque palier ne peut être obtenu qu'une fois par joueur.
 */
public class VoteMilestoneManager {

    public static void checkAndReward(CantalePlugin plugin, UUID playerUuid, int totalVotes) {
        if (!plugin.getConfig().getBoolean("vote.milestones.enabled", true)) return;

        ConfigurationSection tiers = plugin.getConfig().getConfigurationSection("vote.milestones.tiers");
        if (tiers == null) return;

        var player = Bukkit.getPlayer(playerUuid);
        if (player == null || !player.isOnline()) return;
        List<Integer> thresholds = new ArrayList<>();
        for (String key : tiers.getKeys(false)) {
            try { thresholds.add(Integer.parseInt(key)); } catch (NumberFormatException ignored) {}
        }
        Collections.sort(thresholds);

        for (int threshold : thresholds) {
            if (totalVotes >= threshold && claim(plugin, playerUuid, threshold)) {
                String path = String.valueOf(threshold);
                String message = plugin.getConfig().getString("vote.milestones.tiers." + path + ".message", "&6%player% &ea atteint &6" + threshold + " votes &e!");
                String command = plugin.getConfig().getString("vote.milestones.tiers." + path + ".reward-command");

                String playerName = player.getName();

                if (command != null && !command.isBlank()) {
                    VoteRewardManager.runRewardCommand(command, playerName);
                }

                Bukkit.broadcastMessage(ChatColor.translateAlternateColorCodes('&',
                        message.replace("%player%", playerName).replace("%threshold%", String.valueOf(threshold))));
            }
        }
    }

    private static boolean claim(CantalePlugin plugin, UUID playerUuid, int milestone) {
        String insert = plugin.getDatabaseManager().isSQLite() ? "INSERT OR IGNORE" : "INSERT IGNORE";
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) return false;
            try (PreparedStatement stmt = conn.prepareStatement(insert +
                    " INTO vote_milestones (player_uuid, milestone, claimed_at) VALUES (?, ?, ?)")) {
                stmt.setString(1, playerUuid.toString());
                stmt.setInt(2, milestone);
                stmt.setLong(3, java.time.Instant.now().getEpochSecond());
                return stmt.executeUpdate() == 1;
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Vote] Palier non réservé : " + e.getMessage());
            return false;
        }
    }
}
