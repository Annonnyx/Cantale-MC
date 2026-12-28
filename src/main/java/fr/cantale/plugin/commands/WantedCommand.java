package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.wanted.WantedManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WantedCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;
    private final WantedManager wantedManager;

    public WantedCommand(CantalePlugin plugin) {
        this.plugin = plugin;
        this.wantedManager = new WantedManager(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }

        if (args.length == 0) {
            showWantedList(player);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "add":
                if (args.length < 4) {
                    player.sendMessage("§cUsage: /wanted add <joueur> <prix> <raison>");
                    return true;
                }
                handleAdd(player, args);
                break;
            case "staff":
                if (!player.hasPermission("cantale.admin") && !player.hasPermission("cantale.moderator")) {
                    player.sendMessage("§cStaff uniquement.");
                    return true;
                }
                if (args.length < 4) {
                    player.sendMessage("§cUsage: /wanted staff <joueur> <prix> <raison>");
                    return true;
                }
                handleStaff(player, args);
                break;
            case "remove":
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /wanted remove <joueur> [raison]");
                    return true;
                }
                handleRemove(player, args);
                break;
            case "join":
                if (wantedManager.joinHunter(player)) {
                    player.sendMessage("§8[§cWANTED§8] §aTu es chasseur de primes. Alertes co/deco et pings activés.");
                } else {
                    player.sendMessage("§cInscription chasseur impossible (BDD).");
                }
                break;
            case "leave":
                wantedManager.leaveHunter(player);
                player.sendMessage("§8[§cWANTED§8] §7Tu n'es plus chasseur de primes.");
                break;
            case "list":
                showWantedList(player);
                break;
            default:
                player.sendMessage("§7/wanted - Voir les primes");
                player.sendMessage("§7/wanted add <joueur> <prix> <raison> - Mettre une prime");
                player.sendMessage("§7/wanted join|leave - Rôle chasseur de primes");
                player.sendMessage("§7/wanted remove <joueur> <raison> - Retirer une prime (staff)");
                player.sendMessage("§7/wanted staff <joueur> <prix> <raison> - Prime système");
                break;
        }
        return true;
    }

    private void handleAdd(Player issuer, String[] args) {
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            issuer.sendMessage("§cJoueur introuvable.");
            return;
        }
        if (target.getUniqueId().equals(issuer.getUniqueId())) {
            issuer.sendMessage("§cTu ne peux pas poser une prime sur toi-même.");
            return;
        }

        double reward;
        try {
            reward = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            issuer.sendMessage("§cPrix invalide.");
            return;
        }

        String reason = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length));

        if (wantedManager.addWanted(issuer, target, reward, reason)) {
            issuer.sendMessage("§aPrime de §6" + reward + " Cantox §amise sur §e" + target.getName());
        }
    }

    private void handleStaff(Player issuer, String[] args) {
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            issuer.sendMessage("§cJoueur introuvable.");
            return;
        }
        double reward;
        try {
            reward = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            issuer.sendMessage("§cPrix invalide.");
            return;
        }
        String reason = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length));
        if (wantedManager.addWanted(target.getUniqueId(), target.getName(), reward, reason, issuer.getUniqueId())) {
            issuer.sendMessage("§aPrime système posée sur §e" + target.getName());
        }
    }

    private void handleRemove(Player issuer, String[] args) {
        if (!issuer.hasPermission("cantale.admin") && !issuer.hasPermission("cantale.moderator")) {
            issuer.sendMessage("§cSeul le staff peut retirer une prime.");
            return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            issuer.sendMessage("§cJoueur introuvable.");
            return;
        }

        String reason = args.length > 2
                ? String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length))
                : "";

        if (wantedManager.removeWanted(target, reason)) {
            issuer.sendMessage("§aPrime(s) retirée(s) pour §e" + target.getName() + (reason.isBlank() ? "" : " §7(" + reason + ")"));
        } else {
            issuer.sendMessage("§cAucune prime active pour ce joueur.");
        }
    }

    private void showWantedList(Player player) {
        new fr.cantale.plugin.ui.inventory.WantedUI(plugin, player).open();
        player.sendMessage("§7Chasseur : §e/wanted join §7· quitter : §e/wanted leave"
                + (wantedManager.isHunter(player.getUniqueId()) ? " §a(inscrit)" : ""));
    }

    public WantedManager getWantedManager() {
        return wantedManager;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> base = new ArrayList<>(List.of("add", "list", "join", "leave"));
            if (sender.hasPermission("cantale.admin") || sender.hasPermission("cantale.moderator")) {
                base.add("remove");
                base.add("staff");
            }
            return base.stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        return List.of();
    }
}
