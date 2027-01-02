package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.database.PlayerDAO;
import fr.cantale.plugin.lives.LifeManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class CantaleCommand implements CommandExecutor {

    private final CantalePlugin plugin;
    private final PlayerDAO playerDAO;
    private final LifeManager lifeManager;

    public CantaleCommand(CantalePlugin plugin) {
        this.plugin = plugin;
        this.playerDAO = new PlayerDAO(plugin);
        this.lifeManager = plugin.getLifeManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(formatMessage("&cCette commande est réservée aux joueurs."));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("pile")) {
            plugin.getCrateManager().openStack(player, player.getTargetBlockExact(5));
            return true;
        }
        if (args.length == 1 && (args[0].equalsIgnoreCase("reserve") || args[0].equalsIgnoreCase("réserve"))) {
            plugin.getUIManager().getNavigationManager().openUI(player,
                    new fr.cantale.plugin.ui.inventory.RewardReserveUI(plugin, player));
            return true;
        }
        plugin.getUIManager().openMainMenu(player);
        return true;
    }

    private String formatMessage(String msg) {
        String prefix = ChatColor.translateAlternateColorCodes('&', plugin.getConfigManager().getMessagePrefix());
        return prefix + ChatColor.translateAlternateColorCodes('&', msg);
    }
}
