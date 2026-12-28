package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.rshop.KingdomShop;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class KingdomShopBuyUI extends BaseUI {

    private final KingdomShop shop;

    public KingdomShopBuyUI(CantalePlugin plugin, Player player, KingdomShop shop) {
        super(plugin, player, "§8[§6Cantale§8] §7Shop de royaume", 3);
        this.shop = shop;
    }

    @Override
    protected void init() {
        fillEmpty();
        var manager = plugin.getKingdomShopManager();
        KingdomShop live = manager.getAt(manager.blockOf(shop));
        KingdomShop current = live != null ? live : shop;
        int stock = manager.stockOf(current);

        if (!current.configured()) {
            setItem(13, Material.BARRIER, "§cShop non configuré",
                    "§7Un officier doit définir l'item et le prix.");
        } else {
            ItemStack display = current.template().clone();
            ItemMeta meta = display.getItemMeta();
            if (meta != null) {
                List<String> lore = meta.hasLore() && meta.getLore() != null
                        ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
                lore.add("§7Prix unitaire : §6" + (long) current.unitPrice() + " Cantox");
                lore.add("§7Stock : §e" + stock);
                meta.setLore(lore);
                display.setItemMeta(meta);
            }
            setItem(4, display);
            setBuy(11, 1, current, stock);
            setBuy(13, 16, current, stock);
            setBuy(15, 64, current, stock);
        }

        if (manager.canManage(player, plugin.getFactionManager().getFaction(current.factionId()))) {
            setItem(22, Material.ANVIL, "§eConfigurer", "§7Item, prix, retrait du shop");
        }
        if (manager.canRestock(player, current)) {
            setItem(18, Material.CHEST, "§eRéapprovisionner",
                    "§7Ouvre le coffre vanilla",
                    "§7Le stock du shop est le contenu du coffre");
        }
        addNavigationBar(false, true);
    }

    private void setBuy(int slot, int amount, KingdomShop current, int stock) {
        boolean ok = stock >= amount;
        setItem(slot, ok ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE,
                (ok ? "§a" : "§8") + "Acheter x" + amount,
                "§7Total : §6" + (long) (current.unitPrice() * amount) + " Cantox",
                ok ? "§eClic pour acheter" : "§cStock insuffisant");
    }

    @Override
    protected void handleClick(int slot) {
        var manager = plugin.getKingdomShopManager();
        KingdomShop live = manager.getAt(manager.blockOf(shop));
        if (live == null) {
            player.sendMessage("§8[§6RShop§8] §cCe shop n'existe plus.");
            close();
            return;
        }
        if (slot == 11 || slot == 13 || slot == 15) {
            int amount = slot == 11 ? 1 : slot == 13 ? 16 : 64;
            String error = manager.buy(player, live, amount);
            if (error != null) {
                player.sendMessage("§8[§6RShop§8] §c" + error);
            } else {
                player.sendMessage("§8[§6RShop§8] §aAchat x" + amount + " effectué.");
            }
            init();
            return;
        }
        if (slot == 18 && manager.canRestock(player, live)) {
            close();
            manager.openStock(player, live);
            return;
        }
        if (slot == 22 && manager.canManage(player, plugin.getFactionManager().getFaction(live.factionId()))) {
            new KingdomShopConfigUI(plugin, player, live).open();
        }
    }
}
