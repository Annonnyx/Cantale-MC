package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.privatechest.ChestType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class Pc2Command implements CommandExecutor {

    private final CantalePlugin plugin;

    public Pc2Command(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }

        boolean isStaff = player.hasPermission("cantale.admin");
        int chestCount = isStaff ? 3 : plugin.getPrivateChestService().getPrivateChestCount(player.getUniqueId());

        // /pc3 ouvre PC3 ; /pc2 (éventuellement /pc2 3) ouvre PC2/PC3
        String name = command.getName().toLowerCase();
        ChestType target = "pc3".equals(name) ? ChestType.PC3 : ChestType.PC2;
        if (target == ChestType.PC2 && args.length > 0 && args[0].equals("3")) {
            target = ChestType.PC3;
        }

        if (target == ChestType.PC3 && chestCount < 3) {
            player.sendMessage("§8[§6Cantale§8] §cLe 3ème coffre privé (/pc3) se débloque au prestige P6.");
            return true;
        }

        if (target == ChestType.PC2 && chestCount < 2) {
            player.sendMessage("§8[§6Cantale§8] §cLe 2ème coffre privé (/pc2) se débloque au prestige P4.");
            return true;
        }

        plugin.getPrivateChestService().openChest(player, target, isStaff);
        player.sendMessage("§8[§6Cantale§8] §7" + target.getTitle() + " §7ouvert.");
        return true;
    }
}
