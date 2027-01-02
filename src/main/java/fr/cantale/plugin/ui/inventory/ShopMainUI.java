package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.shop.ShopCategory;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Menu principal de la Marché du serveur : sélection d'une catégorie.
 */
public class ShopMainUI extends BaseUI {

    private final CantalePlugin plugin;

    public ShopMainUI(CantalePlugin plugin, Player player) {
        super(plugin, player, "§6Marché du serveur", 4);
        this.plugin = plugin;
    }

    @Override
    protected void init() {
        fillEmpty();

        double balance = plugin.getEconomyManager().getBalance(player);
        setIcon(4, MenuIcons.money(), "§6§lMarché du serveur",
                "§7Votre solde : §e" + (long) balance + " Cantox",
                "§7Plancher de prix garanti — pas le marché réel",
                "§7Le vrai marché entre joueurs, c'est §e/ah");

        List<ShopCategory> categories = plugin.getShopManager().getConfig().getCategories();
        for (int i = 0; i < categories.size(); i++) {
            ShopCategory category = categories.get(i);
            int row = i / 7;
            int col = i % 7;
            int slot = 9 * (row + 1) + 1 + col;
            setItem(slot, category.getIcon(), category.getDisplayName(), "§7Cliquez pour voir les items");
        }

        int customIndex = categories.size();
        int customRow = customIndex / 7;
        int customCol = customIndex % 7;
        int customSlot = 9 * (customRow + 1) + 1 + customCol;
        setIcon(customSlot, MenuIcons.custom(fr.cantale.plugin.custom.CustomItemType.CANTALAME), "§dItems custom",
                "§7Outils, clés, Statio-Lytras, slots",
                "§7Guide en jeu et extensions en Cantox");

        setItem(6,org.bukkit.Material.HOPPER,"§6Tout vendre maintenant","§7Vente immédiate des objets éligibles");
        addNavigationBar(false, true);
    }

    @Override
    protected void handleClick(int slot) {
        if(slot==6){close();player.performCommand("sell all");return;}
        List<ShopCategory> categories = plugin.getShopManager().getConfig().getCategories();
        for (int i = 0; i < categories.size(); i++) {
            int row = i / 7;
            int col = i % 7;
            int expectedSlot = 9 * (row + 1) + 1 + col;
            if (expectedSlot == slot) {
                ShopCategory category = categories.get(i);
                plugin.getUIManager().getNavigationManager().openUI(player,
                        new ShopCategoryUI(plugin, player, category.getId(), 0));
                return;
            }
        }
        int customIndex = categories.size();
        int customSlot = 9 * (customIndex / 7 + 1) + 1 + (customIndex % 7);
        if (slot == customSlot) {
            plugin.getUIManager().getNavigationManager().openUI(player, new CustomShopUI(plugin, player));
        }
    }
}
