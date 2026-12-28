package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.prestige.PrestigeRules;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class PrestigeCommand implements CommandExecutor {

    private final CantalePlugin plugin;

    public PrestigeCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        int points = plugin.getPrestigeManager().getPlayerPoints(player.getUniqueId());
        int tier = PrestigeRules.playerTier(points);
        int next = PrestigeRules.nextPlayerThreshold(points);
        player.sendMessage("§8[§6Prestige§8] §7Joueur §eP" + tier + " §7— §e" + points + " §7pts");
        if (tier < 6) {
            player.sendMessage("§8[§6Prestige§8] §7Prochain palier P" + (tier + 1) + " à §e" + next + " §7pts.");
        } else {
            player.sendMessage("§8[§6Prestige§8] §7Palier maximum atteint.");
        }
        var faction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (faction != null) {
            int k = faction.getPrestige();
            player.sendMessage("§8[§6Prestige§8] §7Royaume §eR" + PrestigeRules.kingdomTier(k)
                    + " §7— §e" + k + " §7pts, §e" + faction.getMaxClaims() + " §7claims.");
        }
        player.sendMessage("§8[§6Prestige§8] §7Sources : /daily, quêtes solo, quêtes de royaume.");
        return true;
    }
}
