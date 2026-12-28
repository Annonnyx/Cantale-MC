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
        boolean statio = plugin.getStatioLytrasService() != null
                && plugin.getStatioLytrasService().isActive(player.getUniqueId());
        if (!canFly(player) && !statio) {
            player.sendMessage("§8[§6Cantale§8] §cLe vol s'obtient au prestige P6, avec l'abonnement QoL Couronnes, ou une Statio-Lytras.");
            return true;
        }
        if (!statio && !inOwnClaim(player)) {
            player.sendMessage("§8[§6Cantale§8] §cLe vol n'est autorisé que dans les claims de ton royaume.");
            return true;
        }
        if (statio && plugin.getCombatTagManager() != null
                && plugin.getCombatTagManager().isInCombat(player.getUniqueId())) {
            player.sendMessage("§8[§6Cantale§8] §cPas de vol Statio-Lytras en combat.");
            return true;
        }
        boolean enable = !player.getAllowFlight();
        player.setAllowFlight(enable);
        player.setFlying(enable);
        player.sendMessage(enable
                ? (statio ? "§8[§6Cantale§8] §aVol Statio-Lytras activé." : "§8[§6Cantale§8] §aVol activé dans tes claims.")
                : "§8[§6Cantale§8] §7Vol désactivé.");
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
        if (plugin.getStatioLytrasService() != null
                && plugin.getStatioLytrasService().isActive(player.getUniqueId())) {
            return true;
        }
        return plugin.getSubscriptionManager() != null
                && fr.cantale.plugin.rank.SubscriptionRules.flyInOwnClaims(
                        plugin.getSubscriptionManager().perkRank(player.getUniqueId()));
    }

    public boolean inOwnClaim(Player player) {
        if (plugin.getFactionManager() == null) {
            return false;
        }
        Faction faction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (faction == null) {
            return false;
        }
        Claim claim = plugin.getFactionManager().getClaimAt(
                player.getWorld().getName(),
                player.getLocation().getChunk().getX(),
                player.getLocation().getChunk().getZ());
        return claim != null && claim.getFactionId() == faction.getId();
    }
}
