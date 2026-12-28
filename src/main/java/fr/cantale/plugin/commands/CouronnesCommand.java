package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Consultation du solde Couronnes. Staff : give / take / qol. Jamais de conversion Cantox.
 */
public final class CouronnesCommand implements CommandExecutor {

    private final CantalePlugin plugin;

    public CouronnesCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("§cUsage : /couronnes <joueur>");
                return true;
            }
            int balance = plugin.getCouronnesManager().getBalance(player.getUniqueId());
            player.sendMessage("§8[§6Couronnes§8] §7Solde : §d" + balance + " Couronnes");
            return true;
        }
        if (!sender.hasPermission("cantale.admin")) {
            sender.sendMessage("§cPermission refusée.");
            return true;
        }
        if (args[0].equalsIgnoreCase("sub")) {
            if (args.length < 4) {
                sender.sendMessage("§7/couronnes sub <joueur> <aventurier|vip|goat> <jours>");
                return true;
            }
            Player subTarget = Bukkit.getPlayerExact(args[1]);
            if (subTarget == null) {
                sender.sendMessage("§cJoueur introuvable (doit être en ligne).");
                return true;
            }
            fr.cantale.plugin.rank.PlayerRank subRank = fr.cantale.plugin.rank.PlayerRank.fromString(args[2]);
            int days;
            try {
                days = Integer.parseInt(args[3]);
            } catch (NumberFormatException e) {
                sender.sendMessage("§cDurée invalide.");
                return true;
            }
            if (!fr.cantale.plugin.rank.SubscriptionRules.isPaid(subRank) || plugin.getSubscriptionManager() == null) {
                sender.sendMessage("§cGrade d'abonnement invalide.");
                return true;
            }
            plugin.getSubscriptionManager().grantPaid(subTarget.getUniqueId(), subRank, days);
            sender.sendMessage("§8[§6Couronnes§8] §aAbonnement §e"
                    + fr.cantale.plugin.rank.SubscriptionRules.chatLabel(subRank)
                    + " §apour §e" + subTarget.getName() + " §a: " + days + " jour(s).");
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage("§7/couronnes give|take <joueur> <montant>");
            sender.sendMessage("§7/couronnes qol <joueur> <jours>");
            sender.sendMessage("§7/couronnes sub <joueur> <aventurier|vip|goat> <jours>");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("§cJoueur introuvable (doit être en ligne).");
            return true;
        }
        if (args[0].equalsIgnoreCase("qol")) {
            int days;
            try {
                days = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                sender.sendMessage("§cDurée invalide.");
                return true;
            }
            long until = days <= 0 ? 0 : (System.currentTimeMillis() / 1000L) + days * 86400L;
            plugin.getCouronnesManager().setQolUntil(target.getUniqueId(), until);
            if (plugin.getPrivateChestService() != null) {
                plugin.getPrivateChestService().syncEnderChestMode(target);
            }
            sender.sendMessage("§8[§6Couronnes§8] §aAbonnement QoL de §e" + target.getName()
                    + " §a: " + (days <= 0 ? "expiré" : days + " jour(s)") + ".");
            return true;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§cMontant invalide.");
            return true;
        }
        boolean ok = args[0].equalsIgnoreCase("give")
                ? plugin.getCouronnesManager().deposit(target.getUniqueId(), amount)
                : args[0].equalsIgnoreCase("take") && plugin.getCouronnesManager().withdraw(target.getUniqueId(), amount);
        if (!ok) {
            sender.sendMessage("§cMouvement Couronnes refusé.");
            return true;
        }
        sender.sendMessage("§8[§6Couronnes§8] §aNouveau solde de §e" + target.getName()
                + "§a : §d" + plugin.getCouronnesManager().getBalance(target.getUniqueId()));
        return true;
    }
}
