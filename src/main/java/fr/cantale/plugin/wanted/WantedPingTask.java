package fr.cantale.plugin.wanted;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.world.WorldRules;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Pings périodiques des cibles wanted vers les chasseurs inscrits.
 */
public final class WantedPingTask {

    private final CantalePlugin plugin;
    private final Map<UUID, Long> lastPing = new HashMap<>();
    private BukkitTask task;

    public WantedPingTask(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L * 15, 20L * 15);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public void alertPresence(Player target, boolean joined) {
        WantedManager manager = plugin.getWantedManager();
        if (manager == null || target == null || !manager.isWanted(target.getUniqueId())) {
            return;
        }
        double total = manager.getTotalBounty(target.getUniqueId());
        String verb = joined ? "s'est connecté" : "s'est déconnecté";
        String line = "§8[§cWANTED§8] §e" + target.getName() + " §7" + verb
                + " ! Prime: §6" + String.format("%.0f", total) + " Cantox";
        for (UUID hunterId : manager.hunters()) {
            Player hunter = Bukkit.getPlayer(hunterId);
            if (hunter != null && hunter.isOnline() && !hunter.getUniqueId().equals(target.getUniqueId())) {
                hunter.sendMessage(line);
            }
        }
        // Les niveaux supérieurs ont déjà un encart détaillé de présence, envoyé sans archivage des coordonnées.
        var bot = plugin.getDiscordBot();
        boolean detailed = manager.getWantedTier(target.getUniqueId()) >= 2 && bot != null && bot.isConnected()
                && bot.getConfig().getMcDeathsChannelId() > 0;
        if (!detailed && plugin.getDiscordRelay() != null) {
            plugin.getDiscordRelay().wanted(joined ? "Wanted — connexion" : "Wanted — déconnexion",
                    "**" + target.getName() + "** " + verb + ".\nPrime totale : "
                            + String.format("%.0f", total) + " Cantox");
        }
    }

    private void tick() {
        WantedManager manager = plugin.getWantedManager();
        if (manager == null) {
            return;
        }
        long now = System.currentTimeMillis() / 1000L;
        for (Wanted wanted : manager.getActiveWantedList()) {
            Player target = Bukkit.getPlayer(wanted.getTargetUuid());
            if (target == null || !target.isOnline()) {
                continue;
            }
            double total = manager.getTotalBounty(target.getUniqueId());
            int interval = WantedRules.pingIntervalSeconds(total);
            Long last = lastPing.get(target.getUniqueId());
            if (last != null && now - last < interval) {
                continue;
            }
            boolean hub = WorldRules.isHub(target.getWorld().getName());
            boolean ownClaim = inOwnKingdomClaim(target);
            if (!WantedRules.pingAllowed(hub, ownClaim)) {
                continue;
            }
            lastPing.put(target.getUniqueId(), now);
            String ping = "§8[§cWANTED§8] §e" + target.getName() + " §7— §f"
                    + target.getWorld().getName() + " "
                    + target.getLocation().getBlockX() + " "
                    + target.getLocation().getBlockY() + " "
                    + target.getLocation().getBlockZ()
                    + " §7(prime §6" + String.format("%.0f", total) + "§7)";
            for (UUID hunterId : manager.hunters()) {
                Player hunter = Bukkit.getPlayer(hunterId);
                if (hunter != null && hunter.isOnline() && !hunter.getUniqueId().equals(target.getUniqueId())) {
                    hunter.sendMessage(ping);
                }
            }
        }
    }

    private boolean inOwnKingdomClaim(Player target) {
        Faction faction = plugin.getFactionManager().getPlayerFaction(target.getUniqueId());
        if (faction == null) {
            return false;
        }
        Faction at = plugin.getFactionManager().getFactionAtClaim(
                target.getWorld().getName(),
                target.getLocation().getChunk().getX(),
                target.getLocation().getChunk().getZ());
        return at != null && at.getId() == faction.getId();
    }
}
