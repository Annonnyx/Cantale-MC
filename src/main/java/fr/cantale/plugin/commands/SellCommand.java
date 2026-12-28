package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.shop.ShopManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * {@code /sell} : alias joueur de {@code /shop sell}.
 */
public final class SellCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;
    private final ShopCommand shopCommand;

    public SellCommand(CantalePlugin plugin) {
        this.plugin = plugin;
        this.shopCommand = new ShopCommand(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage("§8[§6Cantale§8] §7Usage : /sell <item|hand|all> [quantité|all]");
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("all")) {
            ShopManager.ShopResult result = plugin.getShopManager().sellAll(player);
            if (result.isSuccess()) {
                player.sendMessage("§8[§6Cantale§8] §aVendu §e" + result.getQuantity()
                        + " §apour §e" + String.format("%.0f", result.getTotal()) + " Cantox§a.");
            } else {
                player.sendMessage("§8[§6Cantale§8] §c" + result.getMessage());
            }
            return true;
        }
        String[] forwarded = new String[args.length + 1];
        forwarded[0] = "sell";
        System.arraycopy(args, 0, forwarded, 1, args.length);
        return shopCommand.onCommand(sender, command, label, forwarded);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String[] forwarded = new String[args.length + 1];
        forwarded[0] = "sell";
        System.arraycopy(args, 0, forwarded, 1, args.length);
        return shopCommand.onTabComplete(sender, command, alias, forwarded);
    }
}
