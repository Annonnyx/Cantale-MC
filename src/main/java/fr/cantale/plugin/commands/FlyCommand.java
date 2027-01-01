package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Claim;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.prestige.PrestigeRules;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Vol QoL dans les claims de son propre royaume : prestige P6 ou abonnement Couronnes.
 */
public final class FlyCommand implements CommandExecutor {

    private final CantalePlugin plugin;

    public FlyCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        var service = plugin.getStatioLytrasService();
        if (args.length > 0) {
            if (args[0].equalsIgnoreCase("temps")) service.showTime(player);
            else player.sendMessage("§e/fly §7· activer ou couper le vol   §e/fly temps §7· consulter le solde");
            return true;
        }
        if (service.nativeFlight(player)) {
            player.sendMessage("§7Ton mode de jeu gère déjà le vol.");
        } else if (player.getAllowFlight() || player.isFlying()) {
            service.disable(player);
            player.sendMessage(service.isActive(player.getUniqueId()) ? "§7Vol désactivé. Le temps de Statio-Lytras continue de s’écouler."
                    : "§7Vol désactivé.");
        } else if (!service.permitted(player, player.getLocation())) {
            player.sendMessage("§cVol réservé aux claims de ton royaume, hors combat et hors événement.");
        } else if (service.isActive(player.getUniqueId())) {
            service.enable(player, true);
        } else if (canFly(player)) {
            service.enable(player, false);
        } else {
            player.sendMessage("§cIl faut le prestige P6, un abonnement compatible ou une Statio-Lytras.");
        }
        return true;
    }

    public boolean canFly(Player player) {
        if (player.hasPermission("cantale.admin")) {
            return true;
        }
        int points = plugin.getPrestigeManager() == null ? 0
                : plugin.getPrestigeManager().getPlayerPoints(player.getUniqueId());
        if (PrestigeRules.flyUnlocked(points)) {
            return true;
        }
        if (plugin.getCouronnesManager() != null
                && plugin.getCouronnesManager().hasQolSubscription(player.getUniqueId())) {
            return true;
        }
        return plugin.getSubscriptionManager() != null
                && fr.cantale.plugin.rank.SubscriptionRules.flyInOwnClaims(
                        plugin.getSubscriptionManager().perkRank(player.getUniqueId()));
    }

    public boolean inOwnClaim(Player player) {
        return inOwnClaim(player, player.getLocation());
    }

    public boolean inOwnClaim(Player player, org.bukkit.Location pos) {
        if (pos == null || pos.getWorld() == null || plugin.getFactionManager() == null) {
            return false;
        }
        Faction faction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (faction == null) {
            return false;
        }
        Claim claim = plugin.getFactionManager().getClaimAt(
                pos.getWorld().getName(), pos.getBlockX() >> 4, pos.getBlockZ() >> 4);
        return claim != null && claim.getFactionId() == faction.getId();
    }
}
