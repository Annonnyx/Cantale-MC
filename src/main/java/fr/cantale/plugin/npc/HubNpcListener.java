package fr.cantale.plugin.npc;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.persistence.PersistentDataType;

public final class HubNpcListener implements Listener {

    private final CantalePlugin plugin;

    public HubNpcListener(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEntityEvent event) {
        if (plugin.getNPCManager() == null) {
            return;
        }
        String action = event.getRightClicked().getPersistentDataContainer()
                .get(plugin.getNPCManager().typeKey(), PersistentDataType.STRING);
        if (action == null) {
            return;
        }
        event.setCancelled(true);
        plugin.getNPCManager().runAction(event.getPlayer(), action);
    }
}
