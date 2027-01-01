package fr.cantale.plugin.siege;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class SiegeKitItems {

    public static final String PDC_KEY = "siege_kit";
    public static final String RAM_CHARGES = "siege_ram_charges";

    private SiegeKitItems() {
    }

    public static NamespacedKey key(CantalePlugin plugin) {
        return new NamespacedKey(plugin, PDC_KEY);
    }

    public static void buy(CantalePlugin plugin, org.bukkit.entity.Player player, SiegeKitType type) {
        var inv = player.getInventory();
        int slot = inv.firstEmpty();
        if (slot < 0) {
            player.sendMessage("§cLibère un emplacement avant l’achat. Aucun débit.");
            return;
        }
        var item = create(plugin, type);
        if (!plugin.getEconomyManager().withdraw(player.getUniqueId(), type.price())) {
            player.sendMessage("§cPaiement refusé · " + type.price() + " Cantox requis.");
            return;
        }
        inv.setItem(slot, item);
        player.sendMessage("§a" + type.display() + " acheté · §6−" + type.price() + " Cantox");
    }

    public static ItemStack create(CantalePlugin plugin, SiegeKitType type) {
        ItemStack item = new ItemStack(type.material());
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§c" + type.display());
            meta.setLore(List.of("§7Kit de siège Cantale", "§8" + type.id()));
            meta.getPersistentDataContainer().set(key(plugin), PersistentDataType.STRING, type.id());
            if (type == SiegeKitType.BATTERING_RAM) {
                meta.setMaxStackSize(1);
                meta.getPersistentDataContainer().set(
                        new NamespacedKey(plugin, RAM_CHARGES), PersistentDataType.INTEGER, 3);
                meta.setLore(List.of("§7Canalisation sur un mur ennemi", "§7Charges : §e3"));
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public static SiegeKitType typeOf(CantalePlugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        String id = item.getItemMeta().getPersistentDataContainer()
                .get(key(plugin), PersistentDataType.STRING);
        return SiegeKitType.fromId(id);
    }

    public static int ramCharges(CantalePlugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return 0;
        }
        Integer charges = item.getItemMeta().getPersistentDataContainer()
                .get(new NamespacedKey(plugin, RAM_CHARGES), PersistentDataType.INTEGER);
        return charges == null ? 0 : charges;
    }

    public static void setRamCharges(CantalePlugin plugin, ItemStack item, int charges) {
        if (item == null || !item.hasItemMeta()) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(
                new NamespacedKey(plugin, RAM_CHARGES), PersistentDataType.INTEGER, Math.max(0, charges));
        meta.setLore(List.of("§7Canalisation sur un mur ennemi", "§7Charges : §e" + Math.max(0, charges)));
        item.setItemMeta(meta);
    }
}
