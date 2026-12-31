package fr.cantale.plugin.combattant;

import fr.cantale.plugin.rank.PlayerRank;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.projectiles.ProjectileSource;

import java.util.*;

/** La fosse est réservée aux inscrits. La zone publique reste protégée même entre les manches. */
public final class ArenaListener implements Listener {
    private final CombattantManager manager;
    private final NamespacedKey projectileKey;

    public ArenaListener(CombattantManager manager) {
        this.manager = manager;
        projectileKey = new NamespacedKey(manager.plugin,"arena_shot");
    }

    private boolean fighter(Entity e) { return e instanceof Player && manager.isCombattant(e.getUniqueId()); }

    private boolean staff(Player p) {
        var rank = manager.plugin.getRankManager().getRank(p);
        return rank==PlayerRank.ADMIN || rank==PlayerRank.OWNER;
    }

    private boolean forbidden(Player p, Location from, Location to, boolean teleport) {
        if (to == null || manager.transferring(p)) return false;
        Arena a = manager.membership(p);
        if (a != null) {
            if (teleport || !manager.inside(a,to)) return true;
            return manager.round(a).frozen() && (from.getX()!=to.getX() || from.getY()!=to.getY() || from.getZ()!=to.getZ());
        }
        Arena next = manager.zone(to);
        if (manager.inside(next,to) && !manager.inside(next,from)
                && !(staff(p) && manager.round(next).members.isEmpty())) return true;
        return next != null && manager.zone(from)==null && manager.plugin.getCombatTagManager().isInCombat(p);
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void move(PlayerMoveEvent e) {
        if (e.hasChangedPosition() && forbidden(e.getPlayer(),e.getFrom(),e.getTo(),false)) e.setCancelled(true);
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void teleport(PlayerTeleportEvent e) {
        if (forbidden(e.getPlayer(),e.getFrom(),e.getTo(),true)) {
            e.setCancelled(true);
            e.getPlayer().sendMessage("§cTéléportation interdite. La fosse est réservée aux combattants.");
        }
    }

    @EventHandler
    public void vehicle(VehicleMoveEvent e) {
        if (e.getVehicle().isEmpty()) return;
        for (Entity passenger : e.getVehicle().getPassengers()) {
            if (passenger instanceof Player p && forbidden(p,e.getFrom(),e.getTo(),false)) {
                e.getVehicle().removePassenger(p);
                p.teleport(e.getFrom());
            }
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void respawn(PlayerRespawnEvent e) {
        Location target=e.getRespawnLocation();
        if (manager.inside(manager.zone(target),target)) e.setRespawnLocation(target.getWorld().getSpawnLocation());
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        manager.recover(p);
        Arena a = manager.zone(p.getLocation());
        if (manager.inside(a,p.getLocation()) && !staff(p)) p.teleport(p.getWorld().getSpawnLocation());
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void quit(PlayerQuitEvent e) { manager.leave(e.getPlayer(),true); }

    @EventHandler(priority=EventPriority.LOWEST)
    public void death(PlayerDeathEvent e) {
        Player p = e.getEntity();
        if (!fighter(p)) return;
        e.setCancelled(true);
        e.setReviveHealth(Math.min(1,FighterState.maximum(p)));
        e.getDrops().clear();
        e.setDroppedExp(0);
        e.setKeepInventory(true);
        e.setKeepLevel(true);
        e.deathMessage(null);
        manager.markEliminated(p);
    }

    private Player owner(Entity e) {
        if (e instanceof Player p) return p;
        if (e instanceof Projectile shot && shot.getShooter() instanceof Player p) return p;
        if (e instanceof Tameable pet && pet.getOwner() instanceof Player p) return p;
        if (e instanceof TNTPrimed tnt && tnt.getSource() instanceof Player p) return p;
        return null;
    }

    private boolean protectedPlayer(Player p) {
        return fighter(p) || manager.protectedAt(p.getLocation());
    }

    private boolean sameShot(Entity e,Player p) {
        if (!(e instanceof Projectile)) return true;
        var id = e.getPersistentDataContainer().get(projectileKey,PersistentDataType.STRING);
        Arena a = manager.membership(p);
        return a == null ? id == null : manager.round(a).id.equals(id);
    }

    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void damage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player victim)) {
            if (e instanceof EntityDamageByEntityEvent by && fighter(owner(by.getDamager()))) e.setCancelled(true);
            return;
        }
        if (fighter(victim) && !manager.fighting(victim)) { e.setCancelled(true); return; }
        if (protectedPlayer(victim)) {
            switch (e.getCause()) {
                case BLOCK_EXPLOSION, ENTITY_EXPLOSION, FIRE, FIRE_TICK, LAVA, HOT_FLOOR -> {
                    e.setCancelled(true);
                    return;
                }
                default -> { }
            }
        }
        if (!(e instanceof EntityDamageByEntityEvent by)) return;
        Player attacker = owner(e.getDamageSource().getCausingEntity());
        if (attacker == null) attacker = owner(by.getDamager());
        if (by.getDamager().getPersistentDataContainer().has(projectileKey) &&
                (attacker==null || !sameShot(by.getDamager(),attacker))) { e.setCancelled(true); return; }
        if (attacker==null) {
            if (fighter(victim) || (protectedPlayer(victim) && by.getDamager() instanceof Projectile)) e.setCancelled(true);
            return;
        }
        if (!protectedPlayer(attacker) && !protectedPlayer(victim)) return;
        if (!manager.allowed(attacker,victim) || !sameShot(by.getDamager(),attacker)
                || by.getDamager() instanceof Tameable) e.setCancelled(true);
    }

    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void launch(ProjectileLaunchEvent e) {
        Projectile shot = e.getEntity();
        if (!(shot.getShooter() instanceof Player p) || !protectedPlayer(p)) return;
        if (!manager.fighting(p) || shot instanceof EnderPearl || shot instanceof Firework
                || shot instanceof Trident || shot instanceof WindCharge || shot instanceof LingeringPotion) {
            e.setCancelled(true);
            return;
        }
        shot.getPersistentDataContainer().set(projectileKey,PersistentDataType.STRING,manager.round(manager.membership(p)).id);
        if (shot instanceof AbstractArrow arrow) arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
    }

    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void hit(ProjectileHitEvent e) {
        if (!(e.getHitEntity() instanceof Player victim)) return;
        var shot = e.getEntity();
        Player shooter = owner(shot);
        if (!protectedPlayer(victim) && !shot.getPersistentDataContainer().has(projectileKey)
                && (shooter==null || !protectedPlayer(shooter))) return;
        if (shooter==null || !manager.allowed(shooter,victim) || !sameShot(shot,shooter)) e.setCancelled(true);
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void splash(PotionSplashEvent e) {
        var potion=e.getPotion();
        Player shooter=owner(potion);
        boolean marked = potion.getPersistentDataContainer().has(projectileKey);
        for (var target : List.copyOf(e.getAffectedEntities())) {
            if (!(target instanceof Player victim)) continue;
            if (!marked && !protectedPlayer(victim) && (shooter==null || !protectedPlayer(shooter))) continue;
            if (shooter==null || !sameShot(potion,shooter)
                    || !(manager.allowed(shooter,victim) || (victim.equals(shooter) && manager.fighting(shooter))))
                e.setIntensity(victim,0);
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void cloud(AreaEffectCloudApplyEvent e) {
        ProjectileSource source=e.getEntity().getSource();
        e.getAffectedEntities().removeIf(t -> t instanceof Player p &&
                (protectedPlayer(p) || (source instanceof Player shooter && protectedPlayer(shooter))));
    }

    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void combust(EntityCombustByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        Player p=owner(e.getCombuster());
        if ((protectedPlayer(victim) || (p!=null && protectedPlayer(p)))
                && (p==null || !manager.allowed(p,victim) || !sameShot(e.getCombuster(),p))) e.setCancelled(true);
    }

    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void command(PlayerCommandPreprocessEvent e) {
        if (!fighter(e.getPlayer())) return;
        String cmd=e.getMessage().split(" ",2)[0].toLowerCase(Locale.ROOT);
        if (staff(e.getPlayer()) && Set.of("/combattant","/combatant","/arene").contains(cmd)) return;
        e.setCancelled(true);
        e.getPlayer().sendMessage("§cCommandes suspendues pendant le combat.");
    }

    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void inventory(InventoryOpenEvent e) { if (fighter(e.getPlayer())) e.setCancelled(true); }
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void crafting(InventoryClickEvent e) {
        if (fighter(e.getWhoClicked()) && (e.getSlotType()==InventoryType.SlotType.CRAFTING
                || e.getSlotType()==InventoryType.SlotType.RESULT || e.getAction().name().contains("DROP"))) e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void drag(InventoryDragEvent e) {
        if (fighter(e.getWhoClicked()) && e.getRawSlots().stream().anyMatch(i -> i<5)) e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void drop(PlayerDropItemEvent e) { if (fighter(e.getPlayer())) e.setCancelled(true); }
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void pick(EntityPickupItemEvent e) { if (fighter(e.getEntity())) e.setCancelled(true); }
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void caught(PlayerFishEvent e) {
        if (e.getCaught() instanceof Player p && (protectedPlayer(p) || protectedPlayer(e.getPlayer()))) e.setCancelled(true);
    }

    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void portal(PlayerPortalEvent e) {
        if (fighter(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void mount(EntityMountEvent e) {
        if (fighter(e.getEntity()) || (e.getEntity() instanceof Player p && protectedPlayer(p))) e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void interact(PlayerInteractEntityEvent e) {
        if (fighter(e.getPlayer()) || fighter(e.getRightClicked())) e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.LOWEST)
    public void use(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (fighter(p)) {
            if (!manager.fighting(p)) { e.setCancelled(true); return; }
            if (e.getAction()==Action.RIGHT_CLICK_BLOCK) e.setUseInteractedBlock(Event.Result.DENY);
            if (e.hasItem() && (e.getMaterial().isBlock() || e.getMaterial().name().endsWith("_BUCKET")
                    || e.getMaterial().name().endsWith("_SPAWN_EGG") || e.getMaterial()==Material.FLINT_AND_STEEL
                    || e.getMaterial()==Material.FIRE_CHARGE || e.getMaterial()==Material.BUCKET
                    || e.getMaterial().name().contains("BOAT") || e.getMaterial().name().contains("RAFT")
                    || e.getMaterial().name().contains("MINECART") || e.getMaterial()==Material.ARMOR_STAND
                    || e.getMaterial()==Material.END_CRYSTAL || e.getMaterial()==Material.FISHING_ROD)) e.setCancelled(true);
        } else if (e.hasItem() && protectedPlayer(p) && !staff(p) && (e.getMaterial()==Material.FLINT_AND_STEEL
                || e.getMaterial()==Material.FIRE_CHARGE || e.getMaterial()==Material.END_CRYSTAL)) e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void bucket(PlayerBucketEmptyEvent e) {
        if (fighter(e.getPlayer()) || manager.protectedAt(e.getBlock().getLocation())) e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void place(BlockPlaceEvent e) {
        if (fighter(e.getPlayer()) || (manager.protectedAt(e.getBlock().getLocation()) && !staff(e.getPlayer()))) e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void destroy(BlockBreakEvent e) {
        if (fighter(e.getPlayer()) || (manager.protectedAt(e.getBlock().getLocation()) && !staff(e.getPlayer()))) e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void explosion(EntityExplodeEvent e) { e.blockList().removeIf(b -> manager.protectedAt(b.getLocation())); }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void explosion(BlockExplodeEvent e) { e.blockList().removeIf(b -> manager.protectedAt(b.getLocation())); }
}
