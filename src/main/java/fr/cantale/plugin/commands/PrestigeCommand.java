package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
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
        plugin.getUIManager().getNavigationManager().openUI(player,
                new fr.cantale.plugin.ui.inventory.PrestigeUI(plugin, player));
        return true;
    }
}
