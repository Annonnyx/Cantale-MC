package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.collections.CollectionCategory;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class CollectionCategoryUI extends BaseUI {

    private final CollectionCategory category;

    public CollectionCategoryUI(CantalePlugin plugin, Player player, CollectionCategory category) {
        super(plugin, player, MenuText.categoryTitle(MenuIcons.categoryLabel(category)), 6);
        this.category = category;
    }

    @Override
    protected void init() {
        fillEmpty();
        int slot = 0;
        for (String key : category.keys()) {
            if (slot >= 45) break;
            long amt = plugin.getCollectionManager().get(player.getUniqueId(), category.id(), key);
            int next = nextTier(key, amt);
            setIcon(slot, MenuIcons.collection(category, key), "§e" + MenuIcons.label(category, key),
                    "§7Progression : §f" + amt,
                    next >= 0 ? "§7Prochain palier : §f" + category.tiersFor(key).get(next) : "§aTous les paliers atteints",
                    "§7Clique pour voir / réclamer");
            slot++;
        }
        addNavigationBar(true, true);
    }

    private int nextTier(String key, long amt) {
        for (int i = 0; i < category.tiersFor(key).size(); i++) {
            if (amt < category.tiersFor(key).get(i)) return i;
        }
        return -1;
    }

    @Override
    protected void handleClick(int slot) {
        if (slot == size - 9) {
            plugin.getUIManager().goBack(player);
            return;
        }
        if (slot == size - 5) {
            close();
            return;
        }
        if (slot == size - 1) {
            open();
            return;
        }
        if (slot < 0 || slot >= category.keys().size()) return;
        String key = category.keys().get(slot);
        plugin.getUIManager().getNavigationManager()
                .openUI(player, new CollectionTiersUI(plugin, player, category, key));
    }
}
