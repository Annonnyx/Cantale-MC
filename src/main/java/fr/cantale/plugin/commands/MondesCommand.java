package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.ui.inventory.MondesUI;
import fr.cantale.plugin.world.WorldTopology;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * {@code /mondes} (alias {@code /worlds}) : GUI des quatre mondes S1, ou TP direct.
 */
public class MondesCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;
    private final BuildBorderControl border;

    public MondesCommand(CantalePlugin plugin) {
        this.plugin = plugin;
        this.border = new BuildBorderControl(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("bordure")) return border.execute(sender, args);
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        if (args.length == 0) {
            plugin.getUIManager().getNavigationManager().openUI(player, new MondesUI(plugin, player));
            return true;
        }
        String dest = resolve(args[0]);
        if (dest == null) {
            player.sendMessage("§8[§6Cantale§8] §cUsage : /mondes [hub|build|ressources|warzone|bordure]");
            return true;
        }
        World world = Bukkit.getWorld(dest);
        if (world == null) {
            player.sendMessage("§8[§6Cantale§8] §cCe monde n'est pas chargé.");
            return true;
        }
        boolean warzone = WorldTopology.WARZONE.equals(dest);
        plugin.getTeleportDelayManager().requestTeleport(player, world.getSpawnLocation(), false, warzone, () ->
                player.sendMessage("§8[§6Cantale§8] §aTéléporté vers §e" + MondesUI.displayName(dest) + "§a."));
        return true;
    }

    private static String resolve(String raw) {
        String key = raw.toLowerCase(Locale.ROOT);
        return switch (key) {
            case "hub", "spawn", "lobby" -> WorldTopology.HUB;
            case "build", "factions", "faction", "royaume", "claims" -> WorldTopology.FACTIONS;
            case "ressources", "resources", "ressource", "resource", "farm", "mine" -> WorldTopology.RESOURCES;
            case "warzone", "guerre", "pvp" -> WorldTopology.WARZONE;
            default -> null;
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 2 && args[0].equalsIgnoreCase("bordure") && BuildBorderControl.admin(plugin, sender)) {
            return List.of("auto", "fixe", "regle");
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("hub", "build", "ressources", "warzone", "bordure").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}
