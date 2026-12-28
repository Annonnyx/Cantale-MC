package fr.cantale.plugin.rshop;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.ui.inventory.KingdomShopBuyUI;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class KingdomShopListener implements Listener {

    private final CantalePlugin plugin;

    public KingdomShopListener(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null) {
            return;
        }
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        KingdomShop shop = plugin.getKingdomShopManager().getAt(event.getClickedBlock());
        if (shop == null) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (player.isSneaking() && plugin.getKingdomShopManager().canRestock(player, shop)) {
            plugin.getKingdomShopManager().openStock(player, shop);
            return;
        }
        new KingdomShopBuyUI(plugin, player, shop).open();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        Inventory inventory = event.getInventory();
        if (inventory.getType() != InventoryType.CHEST) {
            return;
        }
        Block block = blockFrom(inventory);
        if (block == null) {
            return;
        }
        KingdomShop shop = plugin.getKingdomShopManager().getAt(block);
        if (shop == null) {
            return;
        }
        if (plugin.getKingdomShopManager().canRestock(player, shop) && player.isSneaking()) {
            return;
        }
        event.setCancelled(true);
        new KingdomShopBuyUI(plugin, player, shop).open();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (KingdomShopRules.isShopChest(event.getBlock().getType())) {
            plugin.getKingdomShopManager().removeIfChestGone(event.getBlock());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        for (Block block : event.blockList()) {
            if (KingdomShopRules.isShopChest(block.getType())) {
                plugin.getKingdomShopManager().removeIfChestGone(block);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        for (Block block : event.blockList()) {
            if (KingdomShopRules.isShopChest(block.getType())) {
                plugin.getKingdomShopManager().removeIfChestGone(block);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHopper(InventoryMoveItemEvent event) {
        if (isShopInventory(event.getSource()) || isShopInventory(event.getDestination())) {
            event.setCancelled(true);
        }
    }

    private boolean isShopInventory(Inventory inventory) {
        Block block = blockFrom(inventory);
        return block != null && plugin.getKingdomShopManager().getAt(block) != null;
    }

    private static Block blockFrom(Inventory inventory) {
        InventoryHolder holder = inventory.getHolder();
        if (holder instanceof org.bukkit.block.Chest chest) {
            return chest.getBlock();
        }
        if (holder instanceof org.bukkit.block.DoubleChest doubleChest) {
            if (doubleChest.getLeftSide() instanceof org.bukkit.block.Chest left) {
                return left.getBlock();
            }
        }
        return null;
    }
}
