package fr.cantale.plugin.rshop;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Claim;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.factions.permissions.FactionPermission;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class KingdomShopManager {

    private final CantalePlugin plugin;
    private final KingdomShopDAO dao;
    private final Map<String, KingdomShop> byLocation = new ConcurrentHashMap<>();
    private final Map<Integer, KingdomShop> byId = new ConcurrentHashMap<>();

    public KingdomShopManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.dao = new KingdomShopDAO(plugin);
        reload();
    }

    public void reload() {
        byLocation.clear();
        byId.clear();
        for (KingdomShop shop : dao.loadAll()) {
            cache(shop);
        }
    }

    public KingdomShop getAt(Block block) {
        if (block == null) {
            return null;
        }
        KingdomShop direct = byLocation.get(key(block.getLocation()));
        if (direct != null) {
            return direct;
        }
        for (Location extra : pairedLocations(block)) {
            KingdomShop shop = byLocation.get(key(extra));
            if (shop != null) {
                return shop;
            }
        }
        return null;
    }

    public List<KingdomShop> list(int factionId) {
        List<KingdomShop> shops = new ArrayList<>();
        for (KingdomShop shop : byId.values()) {
            if (shop.factionId() == factionId) {
                shops.add(shop);
            }
        }
        shops.sort((a, b) -> Integer.compare(a.id(), b.id()));
        return shops;
    }

    public int count(int factionId) {
        return list(factionId).size();
    }

    public String create(Player player) {
        Faction faction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (faction == null) {
            return "Vous n'êtes dans aucun royaume.";
        }
        if (!canManage(player, faction)) {
            return "Permission SHOP requise (officier ou chef).";
        }
        Block target = player.getTargetBlockExact(6);
        if (target == null || !KingdomShopRules.isShopChest(target.getType())) {
            return "Regardez un coffre dans un claim de votre royaume.";
        }
        Claim claim = plugin.getFactionManager().getClaimAt(
                target.getWorld().getName(), target.getChunk().getX(), target.getChunk().getZ());
        if (claim == null || claim.getFactionId() != faction.getId()) {
            return "Le coffre doit être dans un claim de votre royaume.";
        }
        if (getAt(target) != null) {
            return "Ce coffre est déjà un shop de royaume.";
        }
        int max = faction.getMaxRshops();
        if (count(faction.getId()) >= max) {
            return "Quota de shops atteint (" + max + "). Montez le prestige du royaume.";
        }
        KingdomShop created = dao.insert(
                faction.getId(),
                target.getWorld().getName(),
                target.getX(), target.getY(), target.getZ(),
                player.getUniqueId().toString());
        if (created == null) {
            return "Impossible d'enregistrer le shop.";
        }
        cache(created);
        return null;
    }

    public String removeLooking(Player player) {
        Faction faction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (faction == null) {
            return "Vous n'êtes dans aucun royaume.";
        }
        if (!canManage(player, faction)) {
            return "Permission SHOP requise (officier ou chef).";
        }
        Block target = player.getTargetBlockExact(6);
        KingdomShop shop = getAt(target);
        if (shop == null || shop.factionId() != faction.getId()) {
            return "Regardez un coffre-shop de votre royaume.";
        }
        unregister(shop);
        return null;
    }

    public String setItem(Player player, KingdomShop shop, ItemStack hand) {
        Faction faction = plugin.getFactionManager().getFaction(shop.factionId());
        if (!canManage(player, faction)) {
            return "Permission SHOP requise.";
        }
        if (hand == null || hand.getType().isAir()) {
            return "Tenez l'item à vendre dans votre main.";
        }
        ItemStack template = hand.clone();
        template.setAmount(1);
        KingdomShop updated = new KingdomShop(
                shop.id(), shop.factionId(), shop.world(), shop.x(), shop.y(), shop.z(),
                template, shop.unitPrice(), shop.createdBy());
        dao.updateOffer(shop.id(), template, shop.unitPrice());
        cache(updated);
        return null;
    }

    public String setPrice(Player player, KingdomShop shop, double price) {
        Faction faction = plugin.getFactionManager().getFaction(shop.factionId());
        if (!canManage(player, faction)) {
            return "Permission SHOP requise.";
        }
        if (price <= 0 || price > 1_000_000_000d) {
            return "Prix unitaire invalide.";
        }
        KingdomShop updated = new KingdomShop(
                shop.id(), shop.factionId(), shop.world(), shop.x(), shop.y(), shop.z(),
                shop.template(), price, shop.createdBy());
        dao.updateOffer(shop.id(), shop.template(), price);
        cache(updated);
        return null;
    }

    public String buy(Player buyer, KingdomShop shop, int amount) {
        if (shop == null || !shop.configured()) {
            return "Ce shop n'est pas encore configuré.";
        }
        if (!KingdomShopRules.isBuyAmount(amount)) {
            return "Quantité invalide.";
        }
        Block block = blockOf(shop);
        if (block == null || !KingdomShopRules.isShopChest(block.getType())) {
            unregister(shop);
            return "Le coffre du shop a disparu.";
        }
        Inventory chest = chestInventory(block);
        if (chest == null) {
            return "Coffre inaccessible.";
        }
        int stock = KingdomShopRules.countStock(chest.getContents(), shop.template());
        if (stock < amount) {
            return "Stock insuffisant (" + stock + ").";
        }
        double total = KingdomShopRules.totalPrice(shop.unitPrice(), amount);
        if (!plugin.getEconomyManager().hasEnough(buyer, total)) {
            return "Solde insuffisant (" + (long) total + " Cantox).";
        }
        ItemStack give = shop.template().clone();
        give.setAmount(amount);
        if (!canFit(buyer, give)) {
            return "Inventaire plein.";
        }
        if (!plugin.getEconomyManager().withdraw(buyer, total)) {
            return "Paiement refusé.";
        }
        if (!removeStock(chest, shop.template(), amount)) {
            plugin.getEconomyManager().deposit(buyer, total);
            return "Stock modifié, achat annulé.";
        }
        buyer.getInventory().addItem(give);
        plugin.getBankManager().creditExternal(shop.factionId(), buyer.getUniqueId(), total,
                "Vente rshop x" + amount);
        return null;
    }

    public int stockOf(KingdomShop shop) {
        Block block = blockOf(shop);
        if (block == null) {
            return 0;
        }
        Inventory chest = chestInventory(block);
        if (chest == null || shop.template() == null) {
            return 0;
        }
        return KingdomShopRules.countStock(chest.getContents(), shop.template());
    }

    public boolean canManage(Player player, Faction faction) {
        if (player == null || faction == null) {
            return false;
        }
        if (player.isOp() || player.hasPermission("cantale.admin")
                || plugin.getAdminBypassManager().isBypassing(player)) {
            return true;
        }
        return plugin.getFactionPermissionManager()
                .hasPermission(faction, player.getUniqueId(), FactionPermission.SHOP);
    }

    public boolean canRestock(Player player, KingdomShop shop) {
        if (player == null || shop == null) {
            return false;
        }
        Faction playerFaction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (playerFaction == null || playerFaction.getId() != shop.factionId()) {
            return player.isOp() || player.hasPermission("cantale.admin")
                    || plugin.getAdminBypassManager().isBypassing(player);
        }
        return plugin.getFactionPermissionManager()
                .hasPermission(playerFaction, player.getUniqueId(), FactionPermission.CONTAINERS)
                || canManage(player, playerFaction);
    }

    public void openStock(Player player, KingdomShop shop) {
        Block block = blockOf(shop);
        Inventory chest = block != null ? chestInventory(block) : null;
        if (chest == null) {
            player.sendMessage("§8[§6RShop§8] §cCoffre introuvable.");
            return;
        }
        player.openInventory(chest);
    }

    public void unregister(KingdomShop shop) {
        if (shop == null) {
            return;
        }
        dao.delete(shop.id());
        byId.remove(shop.id());
        byLocation.remove(shop.locationKey());
    }

    public void removeIfChestGone(Block block) {
        KingdomShop shop = getAt(block);
        if (shop != null) {
            unregister(shop);
        }
    }

    public void removeFaction(int factionId) {
        for (KingdomShop shop : list(factionId)) {
            unregister(shop);
        }
        dao.deleteFaction(factionId);
    }

    public void removeInChunk(String world, int chunkX, int chunkZ) {
        for (KingdomShop shop : new ArrayList<>(byId.values())) {
            if (shop.world().equals(world) && (shop.x() >> 4) == chunkX && (shop.z() >> 4) == chunkZ) {
                unregister(shop);
            }
        }
    }

    public Block blockOf(KingdomShop shop) {
        if (shop == null) {
            return null;
        }
        var world = Bukkit.getWorld(shop.world());
        if (world == null) {
            return null;
        }
        return world.getBlockAt(shop.x(), shop.y(), shop.z());
    }

    private void cache(KingdomShop shop) {
        byId.put(shop.id(), shop);
        byLocation.put(shop.locationKey(), shop);
    }

    private static String key(Location loc) {
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }

    private static List<Location> pairedLocations(Block block) {
        List<Location> locations = new ArrayList<>();
        if (!(block.getState() instanceof Chest chest)) {
            return locations;
        }
        InventoryHolder holder = chest.getInventory().getHolder();
        if (holder instanceof DoubleChest doubleChest) {
            if (doubleChest.getLeftSide() instanceof Chest left) {
                locations.add(left.getLocation());
            }
            if (doubleChest.getRightSide() instanceof Chest right) {
                locations.add(right.getLocation());
            }
        }
        return locations;
    }

    private static Inventory chestInventory(Block block) {
        if (block.getState() instanceof Chest chest) {
            return chest.getInventory();
        }
        if (block.getState() instanceof org.bukkit.block.Container container) {
            return container.getInventory();
        }
        return null;
    }

    private static boolean canFit(Player player, ItemStack give) {
        int remaining = give.getAmount();
        int max = give.getMaxStackSize();
        for (ItemStack slot : player.getInventory().getStorageContents()) {
            if (slot == null || slot.getType().isAir()) {
                remaining -= max;
            } else if (slot.isSimilar(give)) {
                remaining -= Math.max(0, max - slot.getAmount());
            }
            if (remaining <= 0) {
                return true;
            }
        }
        return remaining <= 0;
    }

    private static boolean removeStock(Inventory chest, ItemStack template, int amount) {
        int left = amount;
        ItemStack[] contents = chest.getContents();
        for (int i = 0; i < contents.length && left > 0; i++) {
            ItemStack stack = contents[i];
            if (!KingdomShopRules.matchesTemplate(template, stack)) {
                continue;
            }
            int take = Math.min(left, stack.getAmount());
            stack.setAmount(stack.getAmount() - take);
            if (stack.getAmount() <= 0) {
                contents[i] = null;
            }
            left -= take;
        }
        if (left > 0) {
            return false;
        }
        chest.setContents(contents);
        return true;
    }
}
