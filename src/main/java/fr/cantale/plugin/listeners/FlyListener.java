package fr.cantale.plugin.listeners;

import fr.cantale.plugin.custom.StatioLytrasService;
import org.bukkit.event.*;
import org.bukkit.event.player.*;

public final class FlyListener implements Listener {
    private final StatioLytrasService service;

    public FlyListener(StatioLytrasService service) { this.service = service; }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() != null && event.hasChangedBlock()
                && ((event.getFrom().getBlockX() >> 4) != (event.getTo().getBlockX() >> 4)
                || (event.getFrom().getBlockZ() >> 4) != (event.getTo().getBlockZ() >> 4)))
            service.enforce(event.getPlayer(), event.getTo());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) { service.enforce(event.getPlayer(), event.getTo()); }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onToggle(PlayerToggleFlightEvent event) {
        if (!event.isFlying() || service.nativeFlight(event.getPlayer())) return;
        service.enforce(event.getPlayer(), event.getPlayer().getLocation());
        if (!event.getPlayer().getAllowFlight()) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMode(PlayerGameModeChangeEvent event) { service.disable(event.getPlayer()); }

    @EventHandler public void onQuit(PlayerQuitEvent event) { service.forget(event.getPlayer()); }
}
