package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.rank.PlayerRank;
import fr.cantale.plugin.teleport.Warp;
import fr.cantale.plugin.teleport.WarpManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WarpCommand implements TabExecutor {
    private static final List<String> EDITS = List.of("create", "set", "setspawn", "move", "pvp", "delete", "open", "close", "toggle");
    private static final List<String> READS = List.of("tp", "info", "list");
    private final CantalePlugin plugin;
    private final WarpManager warps;

    public WarpCommand(CantalePlugin plugin) {
        this.plugin = plugin;
        this.warps = plugin.getWarpManager();
    }

    static boolean adminRank(PlayerRank rank) {
        return rank == PlayerRank.ADMIN || rank == PlayerRank.OWNER;
    }

    boolean admin(CommandSender sender) {
        return sender instanceof ConsoleCommandSender || (sender instanceof Player p
                && plugin.getRankManager() != null && adminRank(plugin.getRankManager().getRank(p)));
    }

    static boolean validName(String name) {
        return name.matches("[a-zA-Z0-9_-]{1,32}") && !handles(name.toLowerCase(Locale.ROOT)) && !name.equalsIgnoreCase("tournoi");
    }

    static boolean handles(String sub) {
        return EDITS.contains(sub) || READS.contains(sub);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) return reply(sender, "§cCommande en jeu uniquement.");
        return execute(player, args, false);
    }

    boolean execute(Player player, String[] args, boolean events) {
        String sub = args.length == 0 ? "list" : args[0].toLowerCase(Locale.ROOT);
        String root = events ? "/events " : "/warp ";
        boolean admin = admin(player);
        if (EDITS.contains(sub) && !admin) return reply(player, "§cRéservé aux administrateurs et propriétaires.");
        if (sub.equals("list")) {
            warps.list(player, events, admin);
            if (admin) player.sendMessage("§b" + root + "create <nom> [rayon] §7· Clique sur [Gérer] pour modifier.");
            return true;
        }
        if (!handles(sub)) {
            if (args.length != 1) return reply(player, "§e/warp <nom> ou /warp list");
            warps.teleportWarp(player, args[0]);
            return true;
        }
        boolean create = sub.equals("create") || sub.equals("set");
        boolean legacy = !events && sub.equals("set") && args.length >= 3 && args[2].equalsIgnoreCase("event");
        int required = sub.equals("pvp") ? 3 : legacy ? 3 : 2;
        if (args.length < required || args.length > required + (create ? 1 : 0))
            return reply(player, "§e" + root + sub + " <nom>" + (sub.equals("pvp") ? " <rayon>" : create ? " [rayon]" : ""));
        String name = args[1];
        if ((create || sub.equals("move") || sub.equals("setspawn"))
                && plugin.getCombattantManager().inPit(player.getLocation()))
            return reply(player, "§cPlace le point d’arrivée dans les tribunes, hors de la fosse.");
        Warp warp = warps.findWarp(name);
        int radius = 0;
        if (sub.equals("pvp") || (create && args.length > required)) {
            try { radius = Integer.parseInt(args[args.length - 1]); }
            catch (NumberFormatException e) { radius = -1; }
            if (radius < 0 || radius > Warp.MAX_RADIUS)
                return reply(player, "§cRayon entier entre 0 et " + Warp.MAX_RADIUS + " blocs. 0 retire cette protection PvP.");
        }
        if (create) {
            if (!validName(name)) return reply(player, "§cNom réservé ou invalide. Utilise 1 à 32 lettres sans accent, chiffres, _ ou -.");
            if (warp != null) return reply(player, "§cCe nom est déjà pris.");
            if (!warps.createWarp(name, player.getLocation(), events || legacy, radius)) return failed(player);
        } else {
            if (warp == null || (events && !warp.isEvent()) || (!admin && !warp.isActive()))
                return reply(player, "§cDestination inconnue ou fermée.");
            if (sub.equals("tp")) {
                warps.teleportWarp(player, name);
                return true;
            }
            if (sub.equals("info")) return info(player, warp, admin);
            if (plugin.getMinigameManager() != null && plugin.getMinigameManager().usesSpawn(warp.getId()))
                return reply(player, "§cCe point est utilisé par le mini-jeu. Termine la session avant de le modifier.");
            if (sub.equals("delete")) {
                if (!warps.deleteWarp(name)) return failed(player);
                audit(player, args);
                return reply(player, "§aDestination supprimée · " + warp.getName());
            }
            Warp next = switch (sub) {
                case "move", "setspawn" -> warp.edited(player.getLocation(), warp.isActive(), warp.getPvpRadius());
                case "open", "close", "toggle" -> warp.edited(warp.getLocation(),
                        sub.equals("toggle") ? !warp.isActive() : sub.equals("open"), warp.getPvpRadius());
                case "pvp" -> warp.edited(warp.getLocation(), warp.isActive(), radius);
                default -> throw new IllegalStateException(sub);
            };
            if (!warps.update(next)) return failed(player);
        }
        audit(player, args);
        return info(player, warps.findWarp(name), true);
    }

    private void audit(Player p, String[] args) {
        plugin.getLogger().info("[Destinations] " + p.getName() + " · " + String.join(" ", args));
    }

    private boolean info(Player p, Warp warp, boolean admin) {
        var loc = warp.getLocation();
        String name = warp.getName();
        p.sendMessage("§e" + name + (warp.isActive() ? " §aouvert" : " §cfermé") + " §7· "
                + (loc.isWorldLoaded() ? loc.getWorld().getName() : "monde absent") + " "
                + loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ()
                + " · rayon sans PvP " + warp.getPvpRadius() + " blocs");
        if (admin) {
            Component controls = Component.empty();
            for (String action : List.of("setspawn", "pvp", warp.isActive() ? "close" : "open", "delete")) {
                String command = (warp.isEvent() ? "/events " : "/warp ") + action + " " + name + (action.equals("pvp") ? " " : "");
                controls = controls.append(Component.text("[" + action + "] ", NamedTextColor.AQUA)
                        .clickEvent(ClickEvent.suggestCommand(command)).hoverEvent(Component.text(command)));
            }
            p.sendMessage(controls);
        }
        return true;
    }

    private boolean failed(Player player) {
        return reply(player, "§cModification non enregistrée. Vérifie le monde et la base de données.");
    }

    private static boolean reply(CommandSender sender, String line) {
        sender.sendMessage(line);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return suggestions(sender, args, false);
    }

    List<String> suggestions(CommandSender sender, String[] args, boolean events) {
        boolean admin = admin(sender);
        var options = new ArrayList<String>();
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 1) {
            options.addAll(READS);
            if (admin) options.addAll(EDITS);
        }
        if ((!events && args.length == 1) || (args.length == 2 && !sub.equals("set") && !sub.equals("create")
                && (READS.contains(sub) || sub.equals("join") || (admin && EDITS.contains(sub))))) {
            for (Warp w : warps.getWarps())
                if ((!events || w.isEvent()) && (admin || (w.isActive() && w.getLocation().isWorldLoaded())))
                    options.add(w.getName());
        }
        if (admin && args.length == 3 && !events && sub.equals("set")) options.add("event");
        if (admin && args.length == 3 && (sub.equals("pvp") || sub.equals("create"))) options.addAll(List.of("0","8","16","32"));
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
