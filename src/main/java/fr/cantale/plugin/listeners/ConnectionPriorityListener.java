package fr.cantale.plugin.listeners;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.rank.PlayerRank;
import fr.cantale.plugin.rank.SubscriptionRules;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;

/**
 * Priorité de connexion : slots réservés, kick d'un joueur free seulement
 * si le serveur est plein et qu'un abonné arrive. Staff inchangé.
 */
public final class ConnectionPriorityListener implements Listener {

    private final CantalePlugin plugin;

    public ConnectionPriorityListener(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onLogin(PlayerLoginEvent event) {
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED
                && event.getResult() != PlayerLoginEvent.Result.KICK_FULL) {
            return;
        }
        int max = Bukkit.getMaxPlayers();
        int online = Bukkit.getOnlinePlayers().size();
        if (online < max && event.getResult() == PlayerLoginEvent.Result.ALLOWED) {
            int reserved = SubscriptionRules.reservedSlots();
            int priority = priorityOf(event.getPlayer());
            if (priority <= 0 && online >= Math.max(1, max - reserved)) {
                event.disallow(PlayerLoginEvent.Result.KICK_FULL,
                        "§cServeur plein. Les abonnés gardent une priorité de connexion.");
            }
            return;
        }
        if (online < max) {
            return;
        }
        int joiner = priorityOf(event.getPlayer());
        if (joiner <= 0 && !event.getPlayer().hasPermission("cantale.admin")) {
            event.disallow(PlayerLoginEvent.Result.KICK_FULL, "§cServeur plein.");
            return;
        }
        Player kick = lowestFree();
        if (kick == null) {
            event.disallow(PlayerLoginEvent.Result.KICK_FULL, "§cServeur plein.");
            return;
        }
        kick.kickPlayer("§cUn abonné prioritaire a pris ta place. Reviens dès qu'une place se libère.");
        event.allow();
    }

    private int priorityOf(Player player) {
        if (player.hasPermission("cantale.admin")) {
            return 99;
        }
        if (plugin.getRankManager() != null && plugin.getRankManager().getRank(player).isStaff()) {
            return 99;
        }
        if (plugin.getSubscriptionManager() == null) {
            return 0;
        }
        return SubscriptionRules.joinPriority(plugin.getSubscriptionManager().perkRank(player.getUniqueId()));
    }

    private Player lowestFree() {
        Player chosen = null;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (priorityOf(online) > 0) {
                continue;
            }
            chosen = online;
            break;
        }
        return chosen;
    }
}
