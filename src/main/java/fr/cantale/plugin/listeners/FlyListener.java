package fr.cantale.plugin.listeners;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.commands.FlyCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Coupe le vol S1 dès que le joueur quitte un claim de son royaume.
 * Une Statio-Lytras active autorise le vol hors claim, hors combat.
 */
public final class FlyListener implements Listener {

    private final CantalePlugin plugin;
    private final FlyCommand flyCommand;

    public FlyListener(CantalePlugin plugin, FlyCommand flyCommand) {
        this.plugin = plugin;
        this.flyCommand = flyCommand;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }
        if (event.getFrom().getChunk().equals(event.getTo().getChunk())) {
            return;
        }
        enforce(event.getPlayer());
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        enforce(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        disable(event.getPlayer());
    }

    private void enforce(Player player) {
        if (!player.getAllowFlight() && !player.isFlying()) {
            return;
        }
        if (player.hasPermission("cantale.admin")) {
            return;
        }
        if (statioActive(player) && !inCombat(player)) {
            return;
        }
        if (!flyCommand.canFly(player) || !flyCommand.inOwnClaim(player)) {
            disable(player);
            player.sendMessage("§8[§6Cantale§8] §7Vol coupé : hors claim de ton royaume.");
        }
    }

    private boolean statioActive(Player player) {
        return plugin.getStatioLytrasService() != null
                && plugin.getStatioLytrasService().isActive(player.getUniqueId());
    }

    private boolean inCombat(Player player) {
        return plugin.getCombatTagManager() != null
                && plugin.getCombatTagManager().isInCombat(player.getUniqueId());
    }

    private static void disable(Player player) {
        player.setFlying(false);
        player.setAllowFlight(false);
    }
}
