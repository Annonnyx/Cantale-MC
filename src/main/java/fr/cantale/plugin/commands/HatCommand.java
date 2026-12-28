package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.rank.SubscriptionRules;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class HatCommand implements CommandExecutor {

    private final CantalePlugin plugin;

    public HatCommand(CantalePlugin plugin) {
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
                && SubscriptionRules.hat(plugin.getSubscriptionManager().perkRank(player.getUniqueId()));
        if (!staff && !vip) {
            player.sendMessage("§8[§6Cantale§8] §c/hat est réservé aux abonnements VIP et GOAT.");
            return true;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand == null || hand.getType().isAir()) {
            player.sendMessage("§8[§6Cantale§8] §cTiens un item en main.");
            return true;
        }
        ItemStack helmet = player.getInventory().getHelmet();
        player.getInventory().setHelmet(hand.clone());
        player.getInventory().setItemInMainHand(helmet);
        player.sendMessage("§8[§6Cantale§8] §aChapeau équipé.");
        return true;
    }
}
