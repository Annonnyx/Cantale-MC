package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class DailyCommand implements CommandExecutor {

    private final CantalePlugin plugin;
    /** Base versée à tout le monde. S1 : plus de bonus de grade payant. */
    public static final int BASE_DAILY_CANTOX = fr.cantale.plugin.database.DailyClaimRepository.BASE_CANTOX;

    public DailyCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "command.players-only");
            return true;
        }

        var uuid = player.getUniqueId();
        org.bukkit.Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            var result = plugin.getRankManager().claimDaily(uuid, BASE_DAILY_CANTOX);
            org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> finish(player, result));
        });
        return true;
    }

    private void finish(Player player, fr.cantale.plugin.database.DailyClaimRepository.Result result) {
        if (result == fr.cantale.plugin.database.DailyClaimRepository.Result.UNAVAILABLE) {
            player.sendMessage("§cRécompense non confirmée. Réessaie plus tard.");
        } else if (result == fr.cantale.plugin.database.DailyClaimRepository.Result.ALREADY_CLAIMED) {
            plugin.messages().send(player, "daily.already");
        } else {
            plugin.messages().send(player, "daily.base", BASE_DAILY_CANTOX);
            if (plugin.getSeasonPass() != null) {
                plugin.getSeasonPass().grantPlayXp(player.getUniqueId(),
                        fr.cantale.plugin.cosmetics.SeasonPassRules.XP_DAILY);
            }
            if (plugin.getPrestigeManager() != null) {
                plugin.getPrestigeManager().addPlayerPoints(player.getUniqueId(),
                        fr.cantale.plugin.prestige.PrestigeRules.DAILY_PLAYER_POINTS);
            }
        }
    }
}
