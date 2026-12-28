package fr.cantale.plugin.listeners;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.rank.SubscriptionRules;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

/**
 * Aura cosmétique légère pour l'abonnement GOAT. Aucun effet de jeu.
 */
public final class GoatAuraListener implements Listener {

    private final CantalePlugin plugin;

    public GoatAuraListener(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }
        Player player = event.getPlayer();
        if (plugin.getSubscriptionManager() == null) {
            return;
        }
        if (!SubscriptionRules.goatAura(plugin.getSubscriptionManager().perkRank(player.getUniqueId()))) {
            return;
        }
        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1.1, 0), 1, 0.15, 0.2, 0.15, 0);
    }
}
