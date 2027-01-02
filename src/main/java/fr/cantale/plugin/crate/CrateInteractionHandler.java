package fr.cantale.plugin.crate;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Handlers d'interaction distincts par {@link CrateInteraction}.
 * Emplacements lus depuis {@link CrateConfig} (crate.yml).
 */
public final class CrateInteractionHandler {

    private static final int WATER_CHECK_TICKS = 60;
    private static final int WATER_CHECK_PERIOD = 5;

    private final CantalePlugin plugin;
    private final CrateManager crateManager;
    private final Map<UUID, BukkitTask> pendingWaterChecks = new HashMap<>();

    public CrateInteractionHandler(CantalePlugin plugin, CrateManager crateManager) {
        this.plugin = plugin;
        this.crateManager = crateManager;
    }

    public void handleInteract(PlayerInteractEvent event) {
        if (plugin.getMinigameManager()!=null && plugin.getMinigameManager().isInEvent(event.getPlayer().getUniqueId())) {
            if(crateManager.isCrateItem(event.getItem())) denyVanillaUse(event);
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            if (crateManager.getCrateConfig().isConfiguredTreasureChest(event.getClickedBlock())
                    || crateManager.isCrateItem(event.getItem())) denyVanillaUse(event);
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        CrateConfig config = crateManager.getCrateConfig();
        Block clicked = event.getClickedBlock();

        // Coffre Trésor Public configuré : jamais d'ouverture vanilla
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && config.isConfiguredTreasureChest(clicked)) {
            denyVanillaUse(event);
            CrateType heldType = (item != null && !item.getType().isAir())
                    ? crateManager.getCrateType(item) : null;
            if (heldType == CrateType.RARE) {
                handleRareChest(event, player, item, heldType);
            } else {
                player.sendMessage("§8[§6Cantale§8] §cIl te faut une §9clef du Trésor Public §cpour ouvrir ce coffre.");
            }
            return;
        }

        if (item == null || item.getType().isAir()) {
            return;
        }

        CrateType type = crateManager.getCrateType(item);
        if (type == null) {
            return;
        }

        if (player.isSneaking() && (type == CrateType.VOTE || type == CrateType.RARE || type == CrateType.EPIC)) {
            denyVanillaUse(event);
            crateManager.openStack(player, clicked);
            return;
        }

        switch (type.getInteraction()) {
            case MAILBOX -> handleMailbox(event, player, item, type);
            case RIGHT_CLICK_ANIMATED -> handleRareChest(event, player, item, type);
            case THROW_WATER -> handleThrowWaterWrongInteract(event, player, type);
            case RITUAL_ALTAR -> handleRitualAltar(event, player, item, type);
            case RIGHT_CLICK_TICKET -> handleLegendaryTicket(event, player, item, type);
        }
    }

    public void handleDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        Item dropped = event.getItemDrop();
        ItemStack stack = dropped.getItemStack();

        CrateType type = crateManager.getCrateType(stack);
        if (type == null) {
            return;
        }

        if (type.getInteraction() != CrateInteraction.THROW_WATER) {
            return;
        }

        handleWaterThrow(event, player, dropped, type);
    }

    private void handleMailbox(PlayerInteractEvent event, Player player, ItemStack item, CrateType type) {
        CrateConfig config = crateManager.getCrateConfig();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || !config.isValidMailbox(event.getClickedBlock())) {
            denyVanillaUse(event);
            if (config.hasMailboxLocations()) {
                player.sendMessage("§8[§6Cantale§8] §cDépose le §fCadeau du Roi §cdans la boîte aux lettres au spawn !");
            } else {
                crateManager.sendUsageHint(player, type);
            }
            return;
        }

        denyVanillaUse(event);
        if (!tryBegin(player)) {
            return;
        }

        consumeOne(player, item);
        player.sendMessage("§8[§6Cantale§8] §7Tu glisses le §fCadeau du Roi §7dans la boîte aux lettres...");
        crateManager.openCrate(player, type);
    }

    private void handleRareChest(PlayerInteractEvent event, Player player, ItemStack item, CrateType type) {
        CrateConfig config = crateManager.getCrateConfig();
        if (player.isSneaking()) {
            denyVanillaUse(event);
            crateManager.openStack(player, event.getClickedBlock());
            return;
        }
        if (config.hasChestLocations()) {
            if (event.getAction() != Action.RIGHT_CLICK_BLOCK
                    || !config.isValidTreasureChest(event.getClickedBlock())) {
                denyVanillaUse(event);
                player.sendMessage("§8[§6Cantale§8] §cOuvre le coffre du §9Trésor Public §cau spawn !");
                return;
            }
        }

        denyVanillaUse(event);
        if (!tryBegin(player)) {
            return;
        }

        consumeOne(player, item);
        crateManager.openCrate(player, type);
    }

    private void handleThrowWaterWrongInteract(PlayerInteractEvent event, Player player, CrateType type) {
        denyVanillaUse(event);
        crateManager.sendUsageHint(player, type);
    }

    private void handleWaterThrow(PlayerDropItemEvent event, Player player, Item dropped, CrateType type) {
        if (dropped.getItemStack().getAmount() > 1) {
            event.setCancelled(true);
            player.sendMessage("§8[§6Cantale§8] §cJette tes pièces une par une dans l'eau.");
            return;
        }

        if (crateManager.isOpening(player)) {
            event.setCancelled(true);
            player.sendMessage("§8[§6Cantale§8] §cTu ouvres déjà une caisse...");
            return;
        }

        UUID playerId = player.getUniqueId();
        if (pendingWaterChecks.containsKey(playerId)) {
            event.setCancelled(true);
            player.sendMessage("§eAttends la fin de la première offrande.");
            return;
        }
        dropped.setOwner(playerId);

        final int[] ticks = {0};
        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            ticks[0] += WATER_CHECK_PERIOD;

            if (!player.isOnline() || dropped.isDead() || !dropped.isValid()) {
                cancelWaterCheck(playerId);
                return;
            }

            if (isValidMythicWaterDrop(dropped)) {
                cancelWaterCheck(playerId);
                Location openAt = dropped.getLocation().clone();
                if (crateManager.isOpening(player) || dropped.getItemStack().getAmount() != 1
                        || crateManager.getCrateType(dropped.getItemStack()) != type) {
                    dropped.setOwner(playerId);
                    dropped.setPickupDelay(0);
                    return;
                }
                dropped.remove();
                openAt.getWorld().spawnParticle(org.bukkit.Particle.SPLASH, openAt, 35, .5, .4, .5);
                crateManager.openCrate(player, type);
                return;
            }

            if (ticks[0] >= WATER_CHECK_TICKS) {
                cancelWaterCheck(playerId);
                CrateConfig config = crateManager.getCrateConfig();
                if (config.hasFountainRestriction() && isInWaterFountain(dropped)) {
                    player.sendMessage("§8[§6Cantale§8] §cJette la §dPièce Mythique §cdans la fontaine au spawn !");
                }
            }
        }, WATER_CHECK_PERIOD, WATER_CHECK_PERIOD);

        pendingWaterChecks.put(playerId, task);
    }

    private void handleRitualAltar(PlayerInteractEvent event, Player player, ItemStack item, CrateType type) {
        CrateConfig config = crateManager.getCrateConfig();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || !config.isValidAltar(event.getClickedBlock())) {
            denyVanillaUse(event);
            if (config.hasAltarLocations()) {
                player.sendMessage("§8[§6Cantale§8] §cConsacre la §5Médaille du Tournoi §csur l'autel au spawn !");
            } else {
                crateManager.sendUsageHint(player, type);
            }
            return;
        }

        denyVanillaUse(event);
        if (!tryBegin(player)) {
            return;
        }

        Block altar = event.getClickedBlock();
        Location effectLoc = altar.getLocation().add(0.5, 0.5, 0.5);
        consumeOne(player, item);
        effectLoc.getWorld().spawnParticle(org.bukkit.Particle.ENCHANT, effectLoc, 35, .5, .6, .5);
        crateManager.openCrate(player, type);
    }

    private void handleLegendaryTicket(PlayerInteractEvent event, Player player, ItemStack item, CrateType type) {
        denyVanillaUse(event);
        if (!tryBegin(player)) {
            return;
        }

        consumeOne(player, item);
        crateManager.openCrate(player, type);
    }

    /**
     * Annule l'interaction vanilla (ouverture de coffre, insertion shift-clic
     * d'une stack entière dans un conteneur, pose, etc.).
     */
    private static void denyVanillaUse(PlayerInteractEvent event) {
        event.setCancelled(true);
        event.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
        event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
    }

    private boolean tryBegin(Player player) {
        if (crateManager.isOpening(player)) {
            player.sendMessage("§8[§6Cantale§8] §cTu ouvres déjà une caisse...");
            return false;
        }
        return true;
    }

    private void cancelWaterCheck(UUID playerId) {
        BukkitTask task = pendingWaterChecks.remove(playerId);
        if (task != null) {
            task.cancel();
        }
    }

    /**
     * MYTHIC : dans l'eau ET (si configuré) dans une zone / rayon fontaine.
     */
    private boolean isValidMythicWaterDrop(Item item) {
        if (!isInWaterFountain(item)) {
            return false;
        }
        CrateConfig config = crateManager.getCrateConfig();
        Location loc = item.getLocation();
        if (config.isValidFountainLocation(loc)) {
            return true;
        }
        // Chaudron d'eau sous l'item : tester aussi le bloc du chaudron
        Block below = loc.getBlock().getRelative(0, -1, 0);
        if (below.getType() == Material.WATER_CAULDRON) {
            return config.isValidFountainLocation(below.getLocation());
        }
        return false;
    }

    /** MYTHIC — eau / fontaine uniquement (pas d'autel). */
    static boolean isInWaterFountain(Item item) {
        if (item.isInWater()) {
            return true;
        }

        Block block = item.getLocation().getBlock();
        Material type = block.getType();
        if (type == Material.WATER || type == Material.BUBBLE_COLUMN || type == Material.WATER_CAULDRON) {
            return true;
        }

        Block below = block.getRelative(0, -1, 0);
        Material belowType = below.getType();
        return belowType == Material.WATER_CAULDRON
                || belowType == Material.WATER
                || belowType == Material.BUBBLE_COLUMN;
    }

    private static void consumeOne(Player player, ItemStack item) {
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }
    }
}
