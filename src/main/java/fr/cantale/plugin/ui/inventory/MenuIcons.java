package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.collections.CollectionCategory;
import fr.cantale.plugin.crate.CrateManager;
import fr.cantale.plugin.crate.CrateType;
import fr.cantale.plugin.custom.CustomItemManager;
import fr.cantale.plugin.custom.CustomItemType;
import fr.cantale.plugin.shop.CustomShopCatalog;
import fr.cantale.plugin.quests.GeneratedQuest;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Un aperçu ne porte jamais les tags d’un objet utilisable. */
final class MenuIcons {
    private MenuIcons() {}

    static ItemStack model(Material material, int id) {
        ItemStack icon = new ItemStack(material);
        icon.editMeta(meta -> meta.setCustomModelData(id));
        return icon;
    }

    static ItemStack custom(CustomItemType type) {
        return model(type.getMaterial(), CustomItemManager.getCustomModelData(type));
    }

    static ItemStack key(CrateType type) {
        return model(CrateManager.crateMaterial(type), CrateManager.crateModel(type));
    }

    static ItemStack money() {
        return model(Material.GOLD_NUGGET, 8001);
    }

    static ItemStack shop(CustomShopCatalog.Entry entry) {
        if (entry.customType() != null) return custom(entry.customType());
        if (entry.crateType() != null) return key(entry.crateType());
        return new ItemStack(entry.icon());
    }

    static String materialName(String category, String key) {
        return switch (category) {
            case "mobs" -> key + "_SPAWN_EGG";
            case "mining" -> switch (key) {
                case "ANCIENT_DEBRIS" -> key;
                case "QUARTZ" -> "NETHER_QUARTZ_ORE";
                default -> key + "_ORE";
            };
            case "crops" -> switch (key) {
                case "COCOA" -> "COCOA_BEANS";
                case "CHORUS" -> "CHORUS_FRUIT";
                case "PITCHER_CROP" -> "PITCHER_PLANT";
                default -> key;
            };
            default -> key;
        };
    }

    static Material objective(GeneratedQuest quest) {
        String name = switch (quest.objective()) {
            case KILL_MOB -> materialName("mobs", quest.targetKey());
            case HARVEST -> materialName("crops", quest.targetKey());
            case MINE -> materialName("mining", quest.targetKey());
            case KILL_PLAYER -> "IRON_SWORD";
            case DISTANCE -> "LEATHER_BOOTS";
            case SMELT -> quest.targetKey();
        };
        var icon = Material.getMaterial(name);
        return icon != null && icon.isItem() ? icon : Material.BOOK;
    }

    static ItemStack collection(CollectionCategory category, String key) {
        if ("money".equals(category.id())) return money();
        if ("keys".equals(category.id())) {
            if (key == null || "TOTAL".equals(key)) return key(CrateType.RARE);
            for (var type : CrateType.values()) if (type.name().equals(key)) return key(type);
        }
        if (key == null) return new ItemStack(category.icon());
        Material icon = Material.getMaterial(materialName(category.id(), key));
        return new ItemStack(icon == null || !icon.isItem() ? category.icon() : icon);
    }

    static String categoryLabel(CollectionCategory category) {
        return switch (category.id()) {
            case "mobs" -> "Créatures";
            case "events" -> "Événements";
            default -> category.label();
        };
    }

    static String label(CollectionCategory category, String key) {
        if ("TOTAL".equals(key)) return "keys".equals(category.id()) ? "Toutes les clefs" : categoryLabel(category);
        return switch (key) {
            case "PEAK" -> "Record de Cantox";
            case "HOURS" -> "Heures de jeu";
            case "VOTE" -> "Cadeau du Roi · Vote";
            case "RARE" -> "Trésor Public · Rare";
            case "EPIC" -> "Médaille du Tournoi · Épique";
            case "MYTHIC" -> "Pièce mythique";
            case "LEGENDARY" -> "Ticket d’or · Légendaire";
            default -> fr.cantale.plugin.lang.ItemNames.french(key);
        };
    }
}
