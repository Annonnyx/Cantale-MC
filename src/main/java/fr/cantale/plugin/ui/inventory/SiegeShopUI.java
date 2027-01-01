package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.siege.SiegeKitItems;
import fr.cantale.plugin.siege.SiegeKitType;
import fr.cantale.plugin.siege.WarWindow;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public final class SiegeShopUI extends BaseUI {
    private SiegeKitType selected;

    public SiegeShopUI(CantalePlugin plugin, Player player) {
        super(plugin, player, "§6Cantale §8· Arsenal de siège", 5);
    }

    @Override protected void init() {
        inventory.clear();
        fillEmpty();
        setIcon(4, MenuIcons.money(), "§6" + (long) plugin.getEconomyManager().getBalance(player) + " Cantox",
                "§7Paiement personnel · aucun débit du royaume");
        int slot = 10;
        for (var item : SiegeKitType.values()) {
            setItem(slot, item.material(), "§e" + item.display(), "§6" + item.price() + " Cantox",
                    switch (item) {
                        case SEISMIC_TNT -> "§7Dégâts aux blocs · 40 PV au cœur proche";
                        case THERMAL_TNT -> "§7Faiblesse et lenteur · 15 PV au cœur proche";
                        case BATTERING_RAM -> "§7Brèche · 3 charges · 25 PV au cœur proche";
                        case KINGDOM_HEART -> "§7À poser sur un claim de ton royaume · 200 PV de base";
                    },
                    item == SiegeKitType.KINGDOM_HEART ? "§7Repose après 30 min · 50 000 en banque"
                            : "§7Guerre active · claim ennemi · fenêtre ouverte",
                    "§eClique pour sélectionner");
            slot += 2;
        }
        setItem(28, Material.RED_BANNER, "§6Déclarer la guerre",
                "§7/r war <royaume> · accord des deux royaumes",
                "§7Chaque banque paie " + (long) plugin.getConfigManager().getWarDeclarationCostCantox() + " Cantox",
                "§7/r banniere · officier ou chef", "§7/r peace <royaume> · accord mutuel",
                "§7Paris 18 h – 22 h · " + WarWindow.describe());
        if (selected != null) {
            setItem(31, Material.LIME_DYE, "§aAcheter · " + selected.display(), "§6−" + selected.price() + " Cantox");
            setItem(33, Material.RED_DYE, "§cAnnuler");
        }
        addNavigationBar(true, true);
    }

    @Override protected void handleClick(int slot) {
        if (slot == 31 && selected != null) {
            var purchase = selected;
            selected = null;
            SiegeKitItems.buy(plugin, player, purchase);
        } else if (slot == 33) selected = null;
        else if (slot >= 10 && slot <= 16 && slot % 2 == 0) selected = SiegeKitType.values()[(slot - 10) / 2];
        else return;
        init();
    }
}
