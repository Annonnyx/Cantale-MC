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
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Iterator;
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
            return;
        }
        Player player = event.getPlayer();
        if (type == SiegeKitType.KINGDOM_HEART) {
            event.setCancelled(true);
            String error = plugin.getKingdomHeartManager().place(player, event.getBlockPlaced());
            if (error != null) {
                player.sendMessage("§8[§6Cœur§8] §c" + error);
                return;
            }
            consumeOne(player, hand);
            player.sendMessage("§8[§6Cœur§8] §aCœur de royaume posé.");
            return;
        }
        if (type == SiegeKitType.SEISMIC_TNT || type == SiegeKitType.THERMAL_TNT) {
            if (!canUseKit(player, event.getBlockPlaced())) {
                event.setCancelled(true);
                player.sendMessage("§8[§6Siège§8] §cKit utilisable en guerre, fenêtre 18h–22h, claim ennemi.");
                return;
            }
            event.getBlockPlaced().setMetadata(META, new FixedMetadataValue(plugin, type.id()));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPrime(ExplosionPrimeEvent event) {
        if (!(event.getEntity() instanceof TNTPrimed tnt)) {
            return;
        }
        Block origin = tnt.getLocation().getBlock();
        if (origin.hasMetadata(META)) {
            tnt.setMetadata(META, new FixedMetadataValue(plugin, origin.getMetadata(META).get(0).asString()));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        if (!event.getEntity().hasMetadata(META)) {
            return;
        }
        String id = event.getEntity().getMetadata(META).get(0).asString();
        SiegeKitType type = SiegeKitType.fromId(id);
        if (type == null) {
            return;
        }
        event.blockList().removeIf(block -> isChestLike(block.getType())
                || (plugin.getKingdomHeartManager() != null && plugin.getKingdomHeartManager().isHeartBlock(block)));
        if (type == SiegeKitType.SEISMIC_TNT) {
            event.setYield(0f);
            damageHeartNear(event.getLocation().getBlock(), 40, null);
            Claim claim = claimAt(event.getLocation().getBlock());
            if (claim != null && claim.isPasdic()) {
                event.blockList().removeIf(block -> block.getType() != Material.OBSIDIAN
                        && block.getType() != Material.CRYING_OBSIDIAN
                        && block.getType() != Material.STONE
                        && !block.getType().name().contains("DEEPSLATE"));
            }
        }
        if (type == SiegeKitType.THERMAL_TNT) {
            event.blockList().clear();
            Claim claim = claimAt(event.getLocation().getBlock());
            int duration = claim != null && claim.isPasdic() ? 4 * 20 : 8 * 20;
            for (Player nearby : event.getLocation().getNearbyPlayers(6)) {
                nearby.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, duration, 0));
                nearby.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, duration, 0));
            }
            damageHeartNear(event.getLocation().getBlock(), 15, null);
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
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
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
        int seconds = claim != null && claim.isPasdic() ? 45 : 30;
        Block target = event.getClickedBlock();
        player.sendMessage("§8[§6Siège§8] §eCanalisation du bélier : " + seconds + " s. Reste immobile.");
        BukkitRunnable task = new BukkitRunnable() {
            int left = seconds;

            @Override
            public void run() {
                if (!player.isOnline() || player.getLocation().distanceSquared(target.getLocation()) > 16) {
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
                breach(target);
                ItemStack current = player.getInventory().getItemInMainHand();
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

    private void breach(Block center) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Block block = center.getRelative(dx, dy, dz);
                    if (plugin.getKingdomHeartManager() != null
                            && plugin.getKingdomHeartManager().isHeartBlock(block)) {
                        continue;
                    }
                    if (block.getType() != Material.BEDROCK) {
                        block.setType(Material.AIR);
                    }
                }
            }
        }
    }

    private void damageHeartNear(Block origin, int amount, Player attacker) {
        if (plugin.getKingdomHeartManager() == null || origin == null) {
            return;
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    Block block = origin.getRelative(dx, dy, dz);
                    KingdomHeartManager.Heart heart = plugin.getKingdomHeartManager().getAt(block);
                    if (heart != null) {
                        plugin.getKingdomHeartManager().damage(heart, amount, attacker);
                        return;
                    }
                }
            }
        }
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

    private static void consumeOne(Player player, ItemStack hand) {
        if (hand.getAmount() <= 1) {
            player.getInventory().setItemInMainHand(null);
        } else {
            hand.setAmount(hand.getAmount() - 1);
        }
    }
}
