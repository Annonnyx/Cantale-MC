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

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpawn(org.bukkit.event.entity.CreatureSpawnEvent event) {
        if (!fr.cantale.plugin.world.WorldRules.isHub(event.getLocation().getWorld().getName())) return;
        if (!(event.getEntity() instanceof org.bukkit.entity.Mob)) return;
        if (event.getEntity().getPersistentDataContainer().has(plugin.getNPCManager().typeKey(), PersistentDataType.STRING)) return;
        event.setCancelled(true);
    }

    @EventHandler
    public void onDamage(org.bukkit.event.entity.EntityDamageEvent event) {
        if ((event.getEntity() instanceof org.bukkit.entity.Mannequin || event.getEntity() instanceof org.bukkit.entity.Villager)
                && event.getEntity().getPersistentDataContainer().has(plugin.getNPCManager().typeKey(), PersistentDataType.STRING))
            event.setCancelled(true);
    }

    @EventHandler
    public void onInteractAt(org.bukkit.event.player.PlayerInteractAtEntityEvent event) {
        if (event.getRightClicked() instanceof org.bukkit.entity.Mannequin) onInteract(event);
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
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        plugin.getNPCManager().runAction(event.getPlayer(), action);
    }
}
