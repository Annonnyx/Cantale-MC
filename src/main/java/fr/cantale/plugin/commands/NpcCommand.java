package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.npc.NPCManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class NpcCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;

    public NpcCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        if (!WarpCommand.adminRank(plugin.getRankManager().getRank(player))) {
            player.sendMessage("§cRéservé aux administrateurs et propriétaires.");
            return true;
        }
        if (args.length < 1) {
            player.sendMessage("§7Usage : /npc <create|remove|move|skin|action|list>");
            return true;
        }
        NPCManager npcs = plugin.getNPCManager();
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "list" -> npcs.listNPCs(player);
            case "create" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage : /npc create <type> [nom]");
                    return true;
                }
                String type = args[1];
                String name = args.length >= 3 ? String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length)) : type;
                npcs.createHubNpc(player, type, name);
            }
            case "remove" -> {
                if (args.length >= 2) {
                    try {
                        npcs.removeNPC(player, Integer.parseInt(args[1]));
                    } catch (NumberFormatException e) {
                        player.sendMessage("§cID invalide.");
                    }
                } else {
                    npcs.removeNearest(player);
                }
            }
            case "move", "skin" -> {
                try {
                    if (sub.equals("move") && args.length == 1) npcs.move(player, 0);
                    else if (sub.equals("move") && args.length == 2) npcs.move(player, Integer.parseInt(args[1]));
                    else if (sub.equals("skin") && args.length == 3) npcs.skin(player, Integer.parseInt(args[1]), args[2]);
                    else player.sendMessage("§e/npc move <id> · /npc skin <id> <pseudo|reset>");
                } catch (NumberFormatException e) {
                    player.sendMessage("§cIdentifiant invalide · /npc list");
                }
            }
            case "action" -> {
                if (args.length < 2) {
                    player.sendMessage("§cUsage : /npc action <type>");
                    return true;
                }
                npcs.setNearestAction(player, args[1]);
            }
            default -> player.sendMessage("§7Usage : /npc <create|remove|move|skin|action|list>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player p) || !WarpCommand.adminRank(plugin.getRankManager().getRank(p))) return List.of();
        if (args.length == 2 && List.of("skin","move","remove").contains(args[0].toLowerCase(Locale.ROOT)))
            return plugin.getNPCManager().hubIds().stream().filter(id -> id.startsWith(args[1])).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("skin"))
            return java.util.stream.Stream.concat(java.util.stream.Stream.of("reset"),
                    plugin.getServer().getOnlinePlayers().stream().filter(p::canSee).map(Player::getName))
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT))).toList();
        if (args.length == 1) {
            return List.of("create", "remove", "move", "skin", "action", "list").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("create") || args[0].equalsIgnoreCase("action"))) {
            return NPCManager.HUB_TYPES.stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
