package fr.cantale.plugin.shop;

import fr.cantale.plugin.crate.CrateType;
import fr.cantale.plugin.custom.CustomItemType;
import org.bukkit.Material;

import java.util.List;

/**
 * Catalogue de la catégorie shop « Items custom ».
 * Perso : Couronnes, sauf le slot de home extra (1 000 000 Cantox, prestige max).
 * Royaume : banque de faction, officier+, prestige royaume max.
 */
public final class CustomShopCatalog {

    public static final int EXTRA_HOME_CANTOX = 1_000_000;
    public static final int KINGDOM_SLOT_CANTOX = 1_000_000;

    public enum Pay {
        COURONNES,
        CANTOX,
        BANK
    }

    public enum Kind {
        CUSTOM_ITEM,
        CRATE,
        EXTRA_HOME,
        EXTRA_KINGDOM_HOME,
        EXTRA_RW,
        EXTRA_RSHOP
    }

    public record Entry(
            String id,
            String name,
            Material icon,
            Kind kind,
            Pay pay,
            int price,
            CustomItemType customType,
            CrateType crateType,
            boolean kingdom,
            String... lore
    ) {
    }

    private CustomShopCatalog() {
    }

    public static List<Entry> entries() {
        return List.of(
                new Entry("home-slot", "Slot de home perso", Material.RED_BED, Kind.EXTRA_HOME, Pay.CANTOX,
                        EXTRA_HOME_CANTOX, null, null, false,
                        "Prestige joueur max requis",
                        "Ajoute 1 home personnel"),
                new Entry("cadeau-roi", "Cadeau du Roi", Material.CHEST, Kind.CRATE, Pay.COURONNES,
                        25, null, CrateType.VOTE, false,
                        "Caisse de vote"),
                new Entry("key-rare", "Clef rare", Material.TRIPWIRE_HOOK, Kind.CRATE, Pay.COURONNES,
                        80, null, CrateType.RARE, false,
                        "Trésor Public"),
                new Entry("key-epic", "Clef épique", Material.GOLD_INGOT, Kind.CRATE, Pay.COURONNES,
                        250, null, CrateType.EPIC, false,
                        "Médaille du Tournoi"),
                new Entry("key-mythic", "Clef mythique", Material.NETHER_STAR, Kind.CRATE, Pay.COURONNES,
                        1000, null, CrateType.MYTHIC, false,
                        "Pièce Mythique"),
                new Entry("cantaxe-iron", "Cantaxe Fer", Material.IRON_AXE, Kind.CUSTOM_ITEM, Pay.COURONNES,
                        45, CustomItemType.CANTAXE_IRON, null, false),
                new Entry("cantaxe-diamond", "Cantaxe Diamant", Material.DIAMOND_AXE, Kind.CUSTOM_ITEM, Pay.COURONNES,
                        250, CustomItemType.CANTAXE_DIAMOND, null, false),
                new Entry("cantaxe-netherite", "Cantaxe Netherite", Material.NETHERITE_AXE, Kind.CUSTOM_ITEM, Pay.COURONNES,
                        800, CustomItemType.CANTAXE_NETHERITE, null, false),
                new Entry("pick-diamond", "Pickantaxe Diamant 3x3", Material.DIAMOND_PICKAXE, Kind.CUSTOM_ITEM, Pay.COURONNES,
                        250, CustomItemType.PICKANTAXE_DIAMOND_3X3, null, false),
                new Entry("pick-netherite", "Pickantaxe Netherite 3x3", Material.NETHERITE_PICKAXE, Kind.CUSTOM_ITEM, Pay.COURONNES,
                        800, CustomItemType.PICKANTAXE_NETHERITE_3X3, null, false),
                new Entry("multi-diamond", "Multi-Cantool Diamant", Material.DIAMOND_PICKAXE, Kind.CUSTOM_ITEM, Pay.COURONNES,
                        250, CustomItemType.MULTI_CANTOOL_DIAMOND, null, false),
                new Entry("multi-netherite", "Multi-Cantool Netherite", Material.NETHERITE_PICKAXE, Kind.CUSTOM_ITEM, Pay.COURONNES,
                        800, CustomItemType.MULTI_CANTOOL_NETHERITE, null, false),
                new Entry("cantalame", "Cantalame", Material.NETHERITE_SWORD, Kind.CUSTOM_ITEM, Pay.COURONNES,
                        1000, CustomItemType.CANTALAME, null, false),
                new Entry("statio", "Statio-Lytras", Material.ELYTRA, Kind.CUSTOM_ITEM, Pay.COURONNES,
                        250, CustomItemType.STATIO_LYTRAS, null, false,
                        "15 min de vol dans les claims de ton royaume",
                        "Non équipable"),
                new Entry("kingdom-home", "Slot home de royaume", Material.RED_BED, Kind.EXTRA_KINGDOM_HOME, Pay.BANK,
                        KINGDOM_SLOT_CANTOX, null, null, true,
                        "Officier ou supérieur",
                        "Prestige royaume max",
                        "Payé par la banque"),
                new Entry("kingdom-rw", "Slot /rw", Material.ENDER_PEARL, Kind.EXTRA_RW, Pay.BANK,
                        KINGDOM_SLOT_CANTOX, null, null, true,
                        "Officier ou supérieur",
                        "Prestige royaume max",
                        "Payé par la banque"),
                new Entry("kingdom-rshop", "Slot /rshop", Material.CHEST, Kind.EXTRA_RSHOP, Pay.BANK,
                        KINGDOM_SLOT_CANTOX, null, null, true,
                        "Officier ou supérieur",
                        "Prestige royaume max",
                        "Payé par la banque")
        );
    }

    public static Entry find(String id) {
        if (id == null) {
            return null;
        }
        for (Entry entry : entries()) {
            if (entry.id().equals(id)) {
                return entry;
            }
        }
        return null;
    }
}
