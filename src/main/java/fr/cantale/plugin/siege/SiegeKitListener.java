package fr.cantale.plugin.siege;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Claim;
import fr.cantale.plugin.factions.Faction;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SiegeKitListener implements Listener {

    public static final String META = "cantale_siege_kit";

    private final CantalePlugin plugin;
    private final Map<UUID, BukkitRunnable> ramChannels = new ConcurrentHashMap<>();

    public SiegeKitListener(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        ItemStack hand = event.getItemInHand();
        SiegeKitType type = SiegeKitItems.typeOf(plugin, hand);
        if (type == null) {
            if (event.getBlockPlaced().getType() == Material.TNT) event.getBlockPlaced().removeMetadata(META, plugin);
            return;
        }
        Player player = event.getPlayer();
        if (type == SiegeKitType.BATTERING_RAM) {
            event.setCancelled(true);
            return;
        }
        if (type == SiegeKitType.KINGDOM_HEART) {
            String error = plugin.getKingdomHeartManager().place(player, event.getBlockPlaced());
            if (error != null) {
                event.setCancelled(true);
                player.sendMessage("§8[§6Cœur§8] §c" + error);
                return;
            }
            player.sendMessage("§8[§6Cœur§8] §aCœur de royaume posé.");
            return;
        }
        if (type == SiegeKitType.SEISMIC_TNT || type == SiegeKitType.THERMAL_TNT) {
            if (!canUseKit(player, event.getBlockPlaced())) {
                event.setCancelled(true);
                player.sendMessage("§8[§6Siège§8] §cKit utilisable en guerre, fenêtre 18h–22h, claim ennemi.");
                return;
            }
            event.getBlockPlaced().setMetadata(META, new FixedMetadataValue(plugin,
                    new Charge(type, player.getUniqueId(), claimAt(event.getBlockPlaced()).getFactionId())));
        }
    }

    private record Charge(SiegeKitType type, UUID owner, int defender) {}

    // La TNT se déplace pendant la mèche. Transférer son identité dès l’allumage.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIgnite(EntitySpawnEvent event) {
        if (!(event.getEntity() instanceof TNTPrimed tnt)) return;
        Block origin = tnt.getLocation().getBlock();
        for (var metadata : origin.getMetadata(META)) {
            if (metadata.getOwningPlugin() == plugin && metadata.value() instanceof Charge) {
                tnt.setMetadata(META, metadata);
                origin.removeMetadata(META, plugin);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void clearCharge(BlockBreakEvent event) {
        event.getBlock().removeMetadata(META, plugin);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        if (!(event.getEntity() instanceof TNTPrimed tnt) || !isSiegeKitExplosion(tnt)) return;
        Charge charge = tnt.getMetadata(META).stream().filter(v -> v.getOwningPlugin() == plugin)
                .map(v -> v.value()).filter(Charge.class::isInstance).map(Charge.class::cast).findFirst().orElse(null);
        if (charge == null) return;
        SiegeKitType type = charge.type();
        Player owner = Bukkit.getPlayer(charge.owner());
        Block center = event.getLocation().getBlock();
        if (owner == null || !canUseKit(owner, center) || !sameDefender(center, charge.defender())) {
            event.setCancelled(true);
            return;
        }
        event.blockList().removeIf(block -> !sameDefender(block, charge.defender()) || protectedBlock(block));
        if (type == SiegeKitType.SEISMIC_TNT) {
            event.setYield(0f);
            Claim claim = claimAt(event.getLocation().getBlock());
            if (claim != null && claim.isPasdic()) {
                event.blockList().removeIf(block -> block.getType() != Material.OBSIDIAN
                        && block.getType() != Material.CRYING_OBSIDIAN
                        && block.getType() != Material.STONE
                        && !block.getType().name().contains("DEEPSLATE"));
            }
            if (plugin.getSiegeManager() != null
                    && !plugin.getSiegeManager().recordImpact(charge.defender(), event.blockList())) {
                event.setCancelled(true);
                return;
            }
            damageHeartNear(center, 40, owner);
        }
        if (type == SiegeKitType.THERMAL_TNT) {
            event.blockList().clear();
            Claim claim = claimAt(event.getLocation().getBlock());
            int duration = claim != null && claim.isPasdic() ? 4 * 20 : 8 * 20;
            for (Player nearby : event.getLocation().getNearbyPlayers(6)) {
                nearby.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, duration, 0));
                nearby.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, duration, 0));
            }
            damageHeartNear(center, 15, owner);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreakHeart(BlockBreakEvent event) {
        if (plugin.getKingdomHeartManager() != null
                && plugin.getKingdomHeartManager().isHeartBlock(event.getBlock())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§8[§6Cœur§8] §cLe Cœur ne se casse pas à la main. Utilise le kit de siège.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRam(PlayerInteractEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND
                || event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (SiegeKitItems.typeOf(plugin, hand) != SiegeKitType.BATTERING_RAM) {
            return;
        }
        event.setCancelled(true);
        if (!canUseKit(player, event.getClickedBlock())) {
            player.sendMessage("§8[§6Siège§8] §cBélier utilisable en guerre, fenêtre 18h–22h, claim ennemi.");
            return;
        }
        if (SiegeKitItems.ramCharges(plugin, hand) <= 0) {
            player.sendMessage("§8[§6Siège§8] §cBélier sans charge.");
            return;
        }
        if (ramChannels.containsKey(player.getUniqueId())) {
            player.sendMessage("§8[§6Siège§8] §7Canalisation déjà en cours.");
            return;
        }
        Claim claim = claimAt(event.getClickedBlock());
        int defender = claim.getFactionId();
        int seconds = claim.isPasdic() ? 45 : 30;
        var start = player.getLocation();
        var original = hand.clone();
        Block target = event.getClickedBlock();
        player.sendMessage("§8[§6Siège§8] §eCanalisation du bélier : " + seconds + " s. Reste immobile.");
        BukkitRunnable task = new BukkitRunnable() {
            int left = seconds;

            @Override
            public void run() {
                ItemStack current = player.getInventory().getItemInMainHand();
                if (!player.isOnline() || player.getWorld() != target.getWorld()
                        || !current.equals(original) || player.getLocation().distanceSquared(start) > 1
                        || player.getLocation().distanceSquared(target.getLocation()) > 16
                        || !sameDefender(target, defender) || !canUseKit(player, target)) {
                    player.sendMessage("§8[§6Siège§8] §cCanalisation interrompue.");
                    ramChannels.remove(player.getUniqueId());
                    cancel();
                    return;
                }
                left--;
                if (left > 0) {
                    player.sendActionBar("§cBélier §7" + left + " s");
                    return;
                }
                if (!breach(target, defender)) {
                    player.sendMessage("§cBrèche impossible. Charge conservée.");
                    ramChannels.remove(player.getUniqueId());
                    cancel();
                    return;
                }
                if (SiegeKitItems.typeOf(plugin, current) == SiegeKitType.BATTERING_RAM) {
                    SiegeKitItems.setRamCharges(plugin, current, SiegeKitItems.ramCharges(plugin, current) - 1);
                }
                damageHeartNear(target, 25, player);
                player.sendMessage("§8[§6Siège§8] §aBrèche 3×3 ouverte.");
                ramChannels.remove(player.getUniqueId());
                cancel();
            }
        };
        ramChannels.put(player.getUniqueId(), task);
        task.runTaskTimer(plugin, 20L, 20L);
    }

    public boolean isSiegeKitExplosion(org.bukkit.entity.Entity entity) {
        return entity != null && entity.hasMetadata(META);
    }

    private boolean sameDefender(Block block, int factionId) {
        Claim claim = claimAt(block);
        return claim != null && claim.getFactionId() == factionId;
    }

    private boolean protectedBlock(Block block) {
        return isChestLike(block.getType()) || block.getState() instanceof org.bukkit.inventory.InventoryHolder
                || (plugin.getKingdomHeartManager() != null && plugin.getKingdomHeartManager().isHeartBlock(block))
                || (plugin.getHeritageChunkDAO() != null && plugin.getHeritageChunkDAO().isHeritage(
                        block.getWorld().getName(), block.getX() >> 4, block.getZ() >> 4));
    }

    private boolean breach(Block center, int defender) {
        var blocks = new java.util.ArrayList<Block>(27);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Block block = center.getRelative(dx, dy, dz);
                    if (block.getType().isAir() || !sameDefender(block, defender) || protectedBlock(block)) continue;
                    if (block.getType() != Material.BEDROCK && block.getType().getHardness() >= 0) blocks.add(block);
                }
            }
        }
        if (blocks.isEmpty() || (plugin.getSiegeManager() != null
                && !plugin.getSiegeManager().recordImpact(defender, blocks))) return false;
        blocks.forEach(block -> block.setType(Material.AIR));
        return true;
    }

    private void damageHeartNear(Block origin, int amount, Player attacker) {
        if (plugin.getKingdomHeartManager() == null || origin == null) {
            return;
        }
        Claim targetClaim = claimAt(origin);
        if (targetClaim == null || attacker == null || !canUseKit(attacker, origin)) return;
        // Un seul cœur par royaume. Ne pas parcourir 729 blocs ni charger des chunks voisins.
        var heart = plugin.getKingdomHeartManager().get(targetClaim.getFactionId());
        if (heart == null || !heart.withinReach(origin.getWorld().getName(), origin.getX(), origin.getY(), origin.getZ())) return;
        if (plugin.getHeritageChunkDAO() != null
                && plugin.getHeritageChunkDAO().isHeritage(heart.world(), heart.x() >> 4, heart.z() >> 4)) return;
        plugin.getKingdomHeartManager().damage(heart, amount, attacker);
    }

    private boolean canUseKit(Player player, Block block) {
        if (!WarWindow.isOpen()) {
            return false;
        }
        Claim claim = claimAt(block);
        if (claim == null) {
            return false;
        }
        Faction attacker = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (attacker == null || attacker.getId() == claim.getFactionId()) {
            return false;
        }
        return plugin.getDiplomatieManager() != null
                && plugin.getDiplomatieManager().isAtWar(attacker.getId(), claim.getFactionId());
    }

    private Claim claimAt(Block block) {
        return plugin.getFactionManager().getClaimAt(
                block.getWorld().getName(), block.getChunk().getX(), block.getChunk().getZ());
    }

    private static boolean isChestLike(Material type) {
        return type == Material.CHEST || type == Material.TRAPPED_CHEST || type == Material.BARREL
                || type == Material.SHULKER_BOX || type.name().endsWith("SHULKER_BOX");
    }
}
