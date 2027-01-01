package fr.cantale.plugin.world;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.events.FactionEventType;
import fr.cantale.plugin.factions.Claim;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Sanctuaire : pas de PvP, pas de faim, pas de grief joueur, pas de chute, pas de portail.
 * Ressources et wilderness Build : PvP annulé hors event / combattant / staff.
 * La warzone reste en PvP (drapeau monde). Les claims Build gardent leurs règles de siège.
 */
public final class WorldRulesListener implements Listener {

    private final CantalePlugin plugin;

    public WorldRulesListener(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!WorldRules.isHub(event.getBlock().getWorld().getName())) {
            return;
        }
        if (isStaff(event.getPlayer())) {
            return;
        }
        event.setCancelled(true);
        plugin.messages().send(event.getPlayer(), "world.hub");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!WorldRules.isHub(event.getBlock().getWorld().getName())) {
            return;
        }
        if (isStaff(event.getPlayer())) {
            return;
        }
        event.setCancelled(true);
        plugin.messages().send(event.getPlayer(), "world.hub");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        // Les créatures déjà chargées avant la fermeture du Hub restent dans le monde.
        var source = event.getDamager();
        if (WorldRules.isHub(victim.getWorld().getName()) && (source instanceof org.bukkit.entity.Mob
                || (source instanceof org.bukkit.entity.Projectile shot && shot.getShooter() instanceof org.bukkit.entity.Mob))) {
            event.setCancelled(true);
            return;
        }
        Player attacker = playerDamager(event.getDamager());
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }
        String worldName = victim.getWorld().getName();
        if (WorldRules.pvpForced(worldName)) {
            return;
        }
        if (isCombattant(attacker) || isCombattant(victim)) {
            if (!plugin.getCombattantManager().allowed(attacker,victim)) event.setCancelled(true);
            return;
        }
        if (isStaff(attacker)) {
            return;
        }
        if (WorldRules.isHub(worldName)) {
            event.setCancelled(true);
            plugin.messages().send(attacker, "world.hub-pvp");
            return;
        }
        if (WorldRules.wildernessPvpAllowed(worldName, globalPvpEvent())) {
            return;
        }
        if (WorldRules.isBuild(worldName) && claimAt(victim) != null) {
            return;
        }
        event.setCancelled(true);
        plugin.messages().send(attacker, "world.pvp");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) {
            return;
        }
        if (!WorldRules.fallDamageCancelled(player.getWorld().getName())) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {
        denyHubPortal(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortalTeleport(PlayerTeleportEvent event) {
        PlayerTeleportEvent.TeleportCause cause = event.getCause();
        if (cause != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL
                && cause != PlayerTeleportEvent.TeleportCause.END_PORTAL
                && cause != PlayerTeleportEvent.TeleportCause.END_GATEWAY) {
            return;
        }
        denyHubPortal(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (!denyHubChange(event.getPlayer(), event.getBlock().getWorld().getName())) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (!denyHubChange(event.getPlayer(), event.getBlock().getWorld().getName())) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        if (!WorldRules.isHub(event.getBlock().getWorld().getName())) {
            return;
        }
        if (event.getIgnitingEntity() instanceof Player player && isStaff(player)) {
            return;
        }
        event.setCancelled(true);
        if (event.getIgnitingEntity() instanceof Player player) {
            plugin.messages().send(player, "world.hub");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityPlace(EntityPlaceEvent event) {
        if (event.getEntity().getWorld() == null
                || !WorldRules.isHub(event.getEntity().getWorld().getName())) {
            return;
        }
        Player player = event.getPlayer();
        if (player != null && isStaff(player)) {
            return;
        }
        event.setCancelled(true);
        if (player != null) {
            plugin.messages().send(player, "world.hub");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent event) {
        if (event.getPlayer() == null || event.getEntity().getWorld() == null) {
            return;
        }
        if (!denyHubChange(event.getPlayer(), event.getEntity().getWorld().getName())) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakEvent event) {
        if (event.getEntity().getWorld() == null
                || !WorldRules.isHub(event.getEntity().getWorld().getName())) {
            return;
        }
        if (event instanceof HangingBreakByEntityEvent byEntity
                && byEntity.getRemover() instanceof Player player
                && isStaff(player)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerChangeBlock(EntityChangeBlockEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!denyHubChange(player, event.getBlock().getWorld().getName())) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!WorldRules.isHub(player.getWorld().getName())) {
            return;
        }
        if (event.getFoodLevel() < player.getFoodLevel()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        if (event.getLocation().getWorld() != null
                && WorldRules.isHub(event.getLocation().getWorld().getName())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (WorldRules.isHub(event.getBlock().getWorld().getName())) {
            event.setCancelled(true);
        }
    }

    private void denyHubPortal(Player player, org.bukkit.event.Cancellable event) {
        if (player == null || player.getWorld() == null) {
            return;
        }
        if (WorldRules.portalsAllowed(player.getWorld().getName())) {
            return;
        }
        if (isStaff(player)) {
            return;
        }
        event.setCancelled(true);
        plugin.messages().send(player, "world.portal");
    }

    /** @return {@code true} si l'action du joueur dans le sanctuaire doit être annulée */
    private boolean denyHubChange(Player player, String worldName) {
        if (!WorldRules.isHub(worldName) || isStaff(player)) {
            return false;
        }
        plugin.messages().send(player, "world.hub");
        return true;
    }

    private boolean isStaff(Player player) {
        return player.isOp() || player.hasPermission("cantale.admin")
                || plugin.getAdminBypassManager().isBypassing(player);
    }

    private boolean isCombattant(Player player) {
        return plugin.getCombattantManager() != null
                && plugin.getCombattantManager().isCombattant(player.getUniqueId());
    }

    private boolean globalPvpEvent() {
        return plugin.getFactionEventManager() != null
                && plugin.getFactionEventManager().getActiveType() == FactionEventType.PVP;
    }

    private Claim claimAt(Player victim) {
        if (plugin.getFactionManager() == null || victim.getWorld() == null) {
            return null;
        }
        if (!WorldRules.claimRulesApply(victim.getWorld().getName())) {
            return null;
        }
        return plugin.getFactionManager().getClaimAt(
                victim.getWorld().getName(),
                victim.getLocation().getBlockX() >> 4,
                victim.getLocation().getBlockZ() >> 4);
    }

    private static Player playerDamager(org.bukkit.entity.Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        if (damager instanceof AreaEffectCloud cloud && cloud.getSource() instanceof Player source) {
            return source;
        }
        if (damager instanceof Tameable tameable && tameable.getOwner() instanceof Player owner) {
            return owner;
        }
        return null;
    }
}
