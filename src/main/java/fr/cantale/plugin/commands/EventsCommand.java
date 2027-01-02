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
    private final WarpCommand destinations;

    public EventsCommand(CantalePlugin plugin) {
        this.plugin = plugin;
        destinations = new WarpCommand(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        MinigameManager games = plugin.getMinigameManager();
        if (args.length == 0) {
            if (sender instanceof Player player) {
                if(games!=null) {
                    plugin.getUIManager().getNavigationManager().openUI(player,new fr.cantale.plugin.ui.inventory.EventsUI(plugin,player));
                    return true;
                }
                destinations.execute(player,args,true);
            }
            sender.sendMessage("§8[§6Events§8] §7" + (games == null ? "Moteur indisponible." : games.statusLine()));
            sender.sendMessage("§7/events join §f· jouer  §7/events spectate §f· regarder  §7/events leave §f· quitter");
            sender.sendMessage("§7/events tp <nom> §f· inscrit aussi si le mini-jeu utilise ce point.");
            sender.sendMessage("§7/events pari §f· consulter les paris");
            if (destinations.admin(sender)) {
                sender.sendMessage("§b/events create <nom> [rayon] §7· Crée un point ouvert ici.");
                sender.sendMessage("§b/events setspawn <nom> §7· /events pvp <nom> <rayon sans PvP>");
                sender.sendMessage("§b/events info <nom> §7· open / close / delete <nom>");
                sender.sendMessage("§b/events start <type> [tournoi] [kit|vide|personnel] [nom] §7· /events stop");
                sender.sendMessage("§7Exemple · /events start parkour Course");
            }
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (!(sender instanceof Player player) && !sub.equals("start") && !sub.equals("stop") && !sub.equals("status")) {
            sender.sendMessage("§cCette commande est réservée aux joueurs.");
            return true;
        }
        if (sender instanceof Player p && sub.equals("points")) return destinations.execute(p,new String[0],true);
        if (sender instanceof Player p && sub.equals("pari"))
            return BetCommand.execute(plugin, p, args, destinations.admin(p));
        if (sender instanceof Player p && WarpCommand.handles(sub)) return destinations.execute(p, args, true);
        if (sender instanceof Player p && sub.equals("join") && args.length > 1) {
            String[] tp = args.clone();
            tp[0] = "tp";
            return destinations.execute(p, tp, true);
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
                if (!destinations.admin(sender)) {
                    sender.sendMessage("§cAdministrateurs et propriétaires uniquement.");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§cUsage : /events start <arena|parkour|dropper|koth|manhunt|uhc> [tournoi] [kit|vide|personnel] [nom]");
                    return true;
                }
                MinigameType type = MinigameType.parse(args[1]);
                boolean tournament = args.length >= 3 && args[2].equalsIgnoreCase("tournoi");
                int index = tournament ? 3 : 2;
                var gear=args.length>index?MinigameManager.Loadout.parse(args[index]):null;
                if (gear!=null) index++;
                else gear=MinigameManager.Loadout.PERSONNEL;
                var spawn = args.length > index ? plugin.getWarpManager().findWarp(args[index]) : null;
                if (args.length > index && (args.length != index + 1 || spawn == null)) {
                    sender.sendMessage("§cPoint inconnu. /events start <type> [tournoi] [kit|vide|personnel] [nom]");
                    return true;
                }
                String err = games.startEvent(type, tournament, sender.getName(), spawn, gear);
                sender.sendMessage(err == null ? "§aEvent lancé." : "§c" + err);
            }
            case "stop" -> {
                if (!destinations.admin(sender)) {
                    sender.sendMessage("§cAdministrateurs et propriétaires uniquement.");
                    return true;
                }
                if (args.length != 1) sender.sendMessage("§e/events stop · Pour fermer un point, /events close <nom>");
                else if (games.isActive()) games.end("staff");
                else sender.sendMessage("§7Aucun mini-jeu à arrêter.");
            }
            case "status" -> sender.sendMessage("§8[§6Events§8] §7" + games.statusLine());
            default -> sender.sendMessage("§7/events [join|spectate|leave|status]");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        var opts = new ArrayList<>(destinations.suggestions(sender, args, true));
        boolean admin = destinations.admin(sender);
        if (args.length == 1) {
            opts.addAll(List.of("join", "spectate", "leave", "status", "pari", "points"));
            if (admin) opts.addAll(List.of("start", "stop"));
        } else if (args[0].equalsIgnoreCase("pari")) {
            if (args.length == 2) {
                opts.addAll(List.of("info", "miser"));
                if (admin) opts.addAll(List.of("creer", "fermer", "resultat", "annuler"));
            }
            if (admin && args.length == 4 && args[1].equalsIgnoreCase("creer"))
                opts.addAll(fr.cantale.plugin.database.EventBets.TYPES);
        } else if (admin && args[0].equalsIgnoreCase("start")) {
            if (args.length == 2) opts.addAll(List.of("arena", "parkour", "dropper", "koth", "manhunt", "uhc"));
            if (args.length == 3) opts.add("tournoi");
            int position=(args.length>2 && args[2].equalsIgnoreCase("tournoi"))?4:3;
            if(args.length==position) opts.addAll(List.of("kit","vide","personnel"));
            if(args.length==position || (args.length==position+1 && MinigameManager.Loadout.parse(args[position-1])!=null)) {
                for (var w : plugin.getWarpManager().getWarps())
                    if (w.isEvent() && w.isActive()) opts.add(w.getName());
            }
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return opts.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
