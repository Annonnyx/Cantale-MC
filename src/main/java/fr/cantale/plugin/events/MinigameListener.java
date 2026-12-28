package fr.cantale.plugin.events;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class MinigameListener implements Listener {

    private final CantalePlugin plugin;

    public MinigameListener(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }
        MinigameManager manager = plugin.getMinigameManager();
        if (manager != null) {
            manager.noteMove(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        MinigameManager manager = plugin.getMinigameManager();
        if (manager != null && manager.isInEvent(event.getPlayer().getUniqueId())) {
            manager.leave(event.getPlayer());
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        MinigameManager manager = plugin.getMinigameManager();
        Player victim = event.getEntity();
        if (manager == null || !manager.isParticipant(victim.getUniqueId())) {
            return;
        }
        event.setKeepInventory(true);
        event.getDrops().clear();
        event.setKeepLevel(true);
        event.setDroppedExp(0);
        Player killer = victim.getKiller();
        if (killer != null) {
            manager.addScore(killer.getUniqueId(), 1);
        }
    }
}
