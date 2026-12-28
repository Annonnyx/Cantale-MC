package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.events.MinigameManager;
import fr.cantale.plugin.events.MinigameType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EventsCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;

    public EventsCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        MinigameManager games = plugin.getMinigameManager();
        if (args.length == 0) {
            if (sender instanceof Player player) {
                plugin.getWarpManager().listEvents(player);
            }
            sender.sendMessage("§8[§6Events§8] §7" + (games == null ? "Moteur indisponible." : games.statusLine()));
            sender.sendMessage("§7/events join|spectate|leave · staff : /events start <type> · /events stop");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (!(sender instanceof Player player) && !sub.equals("start") && !sub.equals("stop") && !sub.equals("status")) {
            sender.sendMessage("§cCette commande est réservée aux joueurs.");
            return true;
        }
        if (games == null) {
            sender.sendMessage("§cMoteur d'events indisponible.");
            return true;
        }
        switch (sub) {
            case "join" -> {
                String err = games.join((Player) sender);
                if (err != null) {
                    sender.sendMessage("§c" + err);
                }
            }
            case "spectate", "spec" -> {
                String err = games.spectate((Player) sender);
                if (err != null) {
                    sender.sendMessage("§c" + err);
                }
            }
            case "leave", "quit" -> {
                String err = games.leave((Player) sender);
                if (err != null) {
                    sender.sendMessage("§c" + err);
                }
            }
            case "start" -> {
                if (!sender.hasPermission("cantale.admin") && !sender.hasPermission("cantale.moderator")) {
                    sender.sendMessage("§cStaff uniquement.");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§cUsage : /events start <arena|parkour|dropper|koth|manhunt|uhc> [tournoi]");
                    return true;
                }
                MinigameType type = MinigameType.parse(args[1]);
                boolean tournament = args.length >= 3 && args[2].equalsIgnoreCase("tournoi");
                String err = games.startEvent(type, tournament, sender.getName());
                sender.sendMessage(err == null ? "§aEvent lancé." : "§c" + err);
            }
            case "stop" -> {
                if (!sender.hasPermission("cantale.admin") && !sender.hasPermission("cantale.moderator")) {
                    sender.sendMessage("§cStaff uniquement.");
                    return true;
                }
                games.end("staff");
            }
            case "status" -> sender.sendMessage("§8[§6Events§8] §7" + games.statusLine());
            default -> sender.sendMessage("§7/events [join|spectate|leave|status]");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> opts = new ArrayList<>(List.of("join", "spectate", "leave", "status"));
            if (sender.hasPermission("cantale.admin") || sender.hasPermission("cantale.moderator")) {
                opts.add("start");
                opts.add("stop");
            }
            return opts.stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("start")) {
            return List.of("arena", "parkour", "dropper", "koth", "manhunt", "uhc");
        }
        return List.of();
    }
}
