package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.diplomacy.CasusBelliManager;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.siege.WarWindow;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;
import java.util.Locale;

/**
 * Arbitrage staff des guerres et casus belli. Pas de validation systématique.
 */
public final class WarAdminCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;

    public WarAdminCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("cantale.admin") && !sender.hasPermission("cantale.moderator")
                && !sender.hasPermission("cantale.faction.bypass")) {
            sender.sendMessage("§cStaff uniquement.");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("§7/waradmin approve|deny|start|stop|window|list");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "list" -> list(sender);
            case "approve" -> approve(sender, args);
            case "deny" -> deny(sender, args);
            case "start" -> start(sender, args);
            case "stop" -> stop(sender, args);
            case "window" -> window(sender, args);
            default -> sender.sendMessage("§7/waradmin approve|deny|start|stop|window|list");
        }
        return true;
    }

    private void list(CommandSender sender) {
        CasusBelliManager casus = plugin.getCasusBelliManager();
        if (casus == null) {
            sender.sendMessage("§cCasus belli indisponible.");
            return;
        }
        var open = casus.listOpenPublic();
        if (open.isEmpty()) {
            sender.sendMessage("§7Aucun casus belli ouvert.");
            return;
        }
        for (var c : open) {
            Faction v = plugin.getFactionManager().getFaction(c.victimFactionId());
            Faction a = plugin.getFactionManager().getFaction(c.aggressorFactionId());
            sender.sendMessage("§e#" + c.id() + " §7" + name(v) + " vs " + name(a) + " §8(" + c.reason() + ")");
        }
    }

    private void approve(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage : /waradmin approve <id casus>");
            return;
        }
        try {
            int id = Integer.parseInt(args[1]);
            String err = plugin.getCasusBelliManager().staffApprove(id, sender.getName());
            sender.sendMessage(err == null ? "§aCasus #" + id + " approuvé : guerre forcée." : "§c" + err);
        } catch (NumberFormatException e) {
            sender.sendMessage("§cId invalide.");
        }
    }

    private void deny(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage : /waradmin deny <id casus>");
            return;
        }
        try {
            int id = Integer.parseInt(args[1]);
            String err = plugin.getCasusBelliManager().staffCancel(id, sender.getName());
            sender.sendMessage(err == null ? "§aCasus #" + id + " annulé." : "§c" + err);
        } catch (NumberFormatException e) {
            sender.sendMessage("§cId invalide.");
        }
    }

    private void start(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage : /waradmin start <royaumeA> <royaumeB>");
            return;
        }
        Faction a = plugin.getFactionManager().getFaction(args[1]);
        Faction b = plugin.getFactionManager().getFaction(args[2]);
        if (a == null || b == null) {
            sender.sendMessage("§cRoyaume introuvable.");
            return;
        }
        boolean ok = plugin.getDiplomatieManager().startWarForced(a.getId(), b.getId());
        plugin.getLogger().info("[WarAdmin] " + sender.getName() + " start " + a.getName() + " / " + b.getName());
        sender.sendMessage(ok ? "§aGuerre démarrée par arbitrage." : "§cImpossible de démarrer.");
    }

    private void stop(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage : /waradmin stop <royaumeA> <royaumeB>");
            return;
        }
        Faction a = plugin.getFactionManager().getFaction(args[1]);
        Faction b = plugin.getFactionManager().getFaction(args[2]);
        if (a == null || b == null) {
            sender.sendMessage("§cRoyaume introuvable.");
            return;
        }
        boolean ok = plugin.getDiplomatieManager().forceEndWar(a.getId(), b.getId(), sender.getName());
        sender.sendMessage(ok ? "§aGuerre arrêtée." : "§cPas de guerre active.");
    }

    private void window(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§7Fenêtre : " + WarWindow.describe() + " — /waradmin window auto|open|close");
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "open" -> WarWindow.force(Boolean.TRUE);
            case "close", "closed" -> WarWindow.force(Boolean.FALSE);
            default -> WarWindow.force(null);
        }
        sender.sendMessage("§aFenêtre : " + WarWindow.describe());
        plugin.getLogger().info("[WarAdmin] " + sender.getName() + " window " + WarWindow.describe());
    }

    private static String name(Faction faction) {
        return faction == null ? "?" : faction.getName();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("approve", "deny", "start", "stop", "window", "list");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("window")) {
            return List.of("auto", "open", "close");
        }
        return List.of();
    }
}
