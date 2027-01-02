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
    public void onRespawn(org.bukkit.event.player.PlayerRespawnEvent event) {
        MinigameManager manager = plugin.getMinigameManager();
        if (manager == null) return;
        var point = manager.respawn(event.getPlayer().getUniqueId());
        if (point != null) event.setRespawnLocation(point);
        Player p=event.getPlayer();
        org.bukkit.Bukkit.getScheduler().runTask(plugin,()->{if(p.isOnline()) manager.recover(p);});
    }

    @EventHandler(priority=org.bukkit.event.EventPriority.LOWEST)
    public void onJoin(org.bukkit.event.player.PlayerJoinEvent event) {
        plugin.getMinigameManager().recover(event.getPlayer());
    }

    private boolean playing(org.bukkit.entity.Entity entity) {
        return entity instanceof Player p && plugin.getMinigameManager().isInEvent(p.getUniqueId());
    }

    // Aucun objet de la session ne doit pouvoir quitter l'inventaire sauvegardé.
    @EventHandler(priority=org.bukkit.event.EventPriority.LOWEST)
    public void onDrop(org.bukkit.event.player.PlayerDropItemEvent e){
        if(playing(e.getPlayer())) e.setCancelled(true);
    }
    @EventHandler public void pickup(org.bukkit.event.entity.EntityPickupItemEvent e){
        if(playing(e.getEntity())) e.setCancelled(true);
    }
    @EventHandler public void open(org.bukkit.event.inventory.InventoryOpenEvent e){
        if(playing(e.getPlayer()) && !fr.cantale.plugin.ui.inventory.EventsUI.isMenu(e.getInventory())) e.setCancelled(true);
    }
    @EventHandler public void place(org.bukkit.event.block.BlockPlaceEvent e){
        if(playing(e.getPlayer())) e.setCancelled(true);
    }
    @EventHandler public void mine(org.bukkit.event.block.BlockBreakEvent e){
        if(playing(e.getPlayer())) e.setCancelled(true);
    }
    @EventHandler public void entity(org.bukkit.event.player.PlayerInteractEntityEvent e){
        if(playing(e.getPlayer())) e.setCancelled(true);
    }
    @EventHandler public void block(org.bukkit.event.player.PlayerInteractEvent e) {
        if(!playing(e.getPlayer()) || e.getAction()==org.bukkit.event.block.Action.PHYSICAL) return;
        e.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
        if(e.hasItem() && !e.getMaterial().isEdible() && e.getMaterial()!=org.bukkit.Material.SHIELD
                && e.getMaterial()!=org.bukkit.Material.BOW) e.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
    }
    @EventHandler(priority=org.bukkit.event.EventPriority.LOWEST)
    public void command(org.bukkit.event.player.PlayerCommandPreprocessEvent e){
        if(!playing(e.getPlayer())) return;
        if(!e.getMessage().strip().matches("(?i)/events(?: +(leave|quit|status|stop))?")){
            e.setCancelled(true);
            e.getPlayer().sendMessage("§7Quitte d’abord la session avec §6/events leave");
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (event.isCancelled()) return;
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
