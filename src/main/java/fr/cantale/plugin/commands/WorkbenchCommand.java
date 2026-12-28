package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.rank.SubscriptionRules;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class WorkbenchCommand implements CommandExecutor {

    private final CantalePlugin plugin;

    public WorkbenchCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        boolean staff = player.hasPermission("cantale.admin");
        boolean vip = plugin.getSubscriptionManager() != null
                && SubscriptionRules.workbench(plugin.getSubscriptionManager().perkRank(player.getUniqueId()));
        if (!staff && !vip) {
            player.sendMessage("§8[§6Cantale§8] §c/workbench est réservé aux abonnements VIP et GOAT.");
            return true;
        }
        player.openWorkbench(player.getLocation(), true);
        return true;
    }
}
