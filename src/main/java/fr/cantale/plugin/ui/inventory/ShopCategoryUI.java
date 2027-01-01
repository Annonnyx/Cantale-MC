package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.shop.ShopCategory;
import fr.cantale.plugin.shop.ShopItem;
import fr.cantale.plugin.shop.ShopManager;
import fr.cantale.plugin.lang.ItemNames;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * Liste paginée des items d'une catégorie du shop.
 * Clic gauche = acheter 1, Shift+clic gauche = acheter 64.
 * Clic droit = vendre 1, Shift+clic droit = vendre tout (jusqu'au plafond/disponible).
 */
public class ShopCategoryUI extends BaseUI {

    private static final int PAGE_SIZE = 36; // slots 9..44
    private static final int GRID_START = 9;

    private final CantalePlugin plugin;
    private final String categoryId;
    /** Mutable: pagination must stay on this same inventory/listener (see {@link #setPage}). */
    private int page;
    private List<ShopItem> items;
    /** Clic simple Bedrock : le mode vente remplace l'achat au clic gauche. */
    private boolean sellMode;

    public ShopCategoryUI(CantalePlugin plugin, Player player, String categoryId, int page) {
        super(plugin, player, buildTitle(plugin, categoryId), 6);
        this.plugin = plugin;
        this.categoryId = categoryId;
        this.page = Math.max(0, page);
    }

    private static String buildTitle(CantalePlugin plugin, String categoryId) {
        for (ShopCategory category : plugin.getShopManager().getConfig().getCategories()) {
            if (category.getId().equals(categoryId)) {
                return MenuText.categoryTitle(category.getDisplayName());
            }
        }
        return "§6Boutique";
    }

    /**
     * Change de page sans rouvrir d'inventaire. Ouvrir un nouveau {@code ShopCategoryUI}
     * par page enregistrait un listener puis {@code openInventory} fermait l'ancien —
     * le close sync pouvait désenregistrer la page nouvellement ouverte (clics morts
     * dès la page 1). Une seule entrée dans l'historique → Retour = ShopMainUI.
     */
    private void setPage(int newPage) {
        if (items == null) {
            items = plugin.getShopManager().getConfig().getItemsInCategory(categoryId);
        }
        int maxPage = items.isEmpty() ? 0 : (items.size() - 1) / PAGE_SIZE;
        if (newPage < 0 || newPage > maxPage || newPage == page) return;
        this.page = newPage;
        init();
    }

    @Override
    protected void init() {
        // clear: sinon les slots de la page précédente restent (dernière page incomplète,
        // disparition du bouton « suivante », etc.)
        inventory.clear();
        fillEmpty();
        this.items = plugin.getShopManager().getConfig().getItemsInCategory(categoryId);

        double balance = plugin.getEconomyManager().getBalance(player);
        setIcon(4, MenuIcons.money(), "§6§lVotre solde", "§e" + (long) balance + " Cantox");
        if ("GUERRE".equals(categoryId)) {
            setItem(2, Material.RED_BANNER, "§cArsenal de siège",
                    "§7Cœur, bélier et TNT de siège", "§eOuvrir les achats et les règles de guerre");
        }
        setItem(6, sellMode ? Material.HOPPER : Material.CHEST,
                sellMode ? "§c§lMode vente" : "§a§lMode achat",
                "§7Clic simple : bascule achat / vente",
                "§7Bedrock : active la vente sans clic droit");

        int from = page * PAGE_SIZE;
        int to = Math.min(items.size(), from + PAGE_SIZE);
        for (int i = from; i < to; i++) {
            ShopItem shopItem = items.get(i);
            setItem(GRID_START + (i - from), shopItem.getMaterial(), buildDisplayName(shopItem), buildLore(shopItem));
        }

        setItem(size - 9, Material.ARROW, "§fRetour", "§7Revenir aux catégories");
        if (page > 0) {
            setItem(size - 6, Material.PAPER, "§ePage précédente");
        }
        setItem(size - 5, Material.BARRIER, "§cFermer");
        if (to < items.size()) {
            setItem(size - 4, Material.PAPER, "§ePage suivante");
        }
        setItem(size - 1, Material.COMPASS, "§eActualiser");
    }

    private String buildDisplayName(ShopItem item) {
        return "§e" + ItemNames.french(item.getMaterial().name());
    }

    private String[] buildLore(ShopItem item) {
        List<String> lore = new ArrayList<>();
        lore.add("");
        if (item.isBuyEnabled()) {
            lore.add("§aAchat : §6" + format(item.getBuyPrice()) + " Cantox/u");
            int remainingBuy = plugin.getShopManager().getRemainingBuyToday(player, item.getMaterial());
            if (remainingBuy >= 0) lore.add("§7Achat restant aujourd'hui : §e" + remainingBuy);
        } else {
            lore.add("§7Achat indisponible");
        }
        if (item.isSellEnabled()) {
            lore.add("§cVente : §6" + format(item.getSellPrice()) + " Cantox/u");
            int remainingSell = plugin.getShopManager().getRemainingSellToday(player, item.getMaterial());
            if (remainingSell >= 0) lore.add("§7Vente restante aujourd'hui : §e" + remainingSell);
        } else {
            lore.add("§7Vente indisponible");
        }
        lore.add("");
        if (item.isBuyEnabled() && !sellMode) {
            lore.add("§fGauche §7acheter 1");
            lore.add("§fMaj + gauche §7acheter 64");
        }
        if (item.isSellEnabled()) {
            String click = sellMode ? "gauche ou droit" : "droit";
            lore.add("§fClic " + click + " §7vendre 1");
            lore.add("§fMaj + clic " + click + " §7tout vendre");
        } else if (sellMode) lore.add("§cPasse en mode achat.");
        return lore.toArray(new String[0]);
    }

    private String format(double amount) {
        return amount == Math.floor(amount) ? String.valueOf((long) amount) : String.format("%.2f", amount);
    }

    @Override
    protected void handleClick(int slot) {
        // Non utilisé : onClick est entièrement redéfini ci-dessous pour distinguer achat/vente.
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        // Identity check: all pages of a category share the same title.
        if (event.getView().getTopInventory() != inventory) return;
        if (!event.getWhoClicked().equals(player)) return;

        Inventory top = event.getView().getTopInventory();
        Inventory clicked = event.getClickedInventory();

        if (clicked == top || event.isShiftClick()) {
            event.setCancelled(true);
        }
        if (clicked != top) return;

        int slot = event.getSlot();
        if (slot < 0 || slot >= size) return;

        if (slot == size - 9) {
            // Une seule ShopCategoryUI dans la pile → revient à ShopMainUI depuis n'importe quelle page.
            plugin.getUIManager().getNavigationManager().goBack(player);
            return;
        }
        if (slot == size - 6 && page > 0) {
            setPage(page - 1);
            return;
        }
        if (slot == size - 5) {
            close();
            return;
        }
        if (slot == size - 4 && (page + 1) * PAGE_SIZE < items.size()) {
            setPage(page + 1);
            return;
        }
        if (slot == size - 1) {
            init();
            return;
        }
        if (slot == 2 && "GUERRE".equals(categoryId)) {
            plugin.getUIManager().getNavigationManager().openUI(player, new SiegeShopUI(plugin, player));
            return;
        }
        if (slot == 6) {
            sellMode = !sellMode;
            init();
            return;
        }

        int index = page * PAGE_SIZE + (slot - GRID_START);
        if ((!event.isLeftClick() && !event.isRightClick()) || slot < GRID_START || slot >= GRID_START + PAGE_SIZE || index < 0 || index >= items.size()) return;
        ShopItem shopItem = items.get(index);

        boolean selling = sellMode || event.isRightClick();
        if (selling) {
            int quantity = event.isShiftClick() ? Integer.MAX_VALUE : 1;
            ShopManager.ShopResult result = plugin.getShopManager().sell(player, shopItem.getMaterial(), quantity);
            handleResult(result, shopItem.getMaterial(), false);
        } else {
            int quantity = event.isShiftClick() ? 64 : 1;
            ShopManager.ShopResult result = plugin.getShopManager().buy(player, shopItem.getMaterial(), quantity);
            handleResult(result, shopItem.getMaterial(), true);
        }
    }

    private void handleResult(ShopManager.ShopResult result, Material material, boolean buying) {
        if (!result.isSuccess()) {
            player.sendMessage("§8[§6Cantale§8] §c" + result.getMessage());
            return;
        }
        String action = buying ? "Achat" : "Vente";
        String verb = buying ? "payé" : "reçu";
        player.sendMessage("§8[§6Cantale§8] §a" + action + " : §e" + ItemNames.french(material.name()) + " §7x" + result.getQuantity()
                + " §a— " + verb + " §6" + format(result.getTotal()) + " Cantox");
        init();
    }
}
