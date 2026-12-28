package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.rshop.KingdomShop;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class KingdomShopConfigUI extends BaseUI {

    private final KingdomShop shop;

    public KingdomShopConfigUI(CantalePlugin plugin, Player player, KingdomShop shop) {
        super(plugin, player, "§8[§6Cantale§8] §7Configurer le shop", 3);
        this.shop = shop;
    }

    @Override
    protected void init() {
        fillEmpty();
        var manager = plugin.getKingdomShopManager();
        KingdomShop live = manager.getAt(manager.blockOf(shop));
        KingdomShop current = live != null ? live : shop;

        ItemStack hand = player.getInventory().getItemInMainHand();
        setItem(11, Material.HOPPER, "§eDéfinir l'item",
                "§7Prend l'item tenu en main",
                hand == null || hand.getType().isAir() ? "§cMain vide" : "§7Main : §f" + hand.getType().name());
        setItem(13, Material.GOLD_INGOT, "§eDéfinir le prix",
                "§7Prix actuel : §6" + (long) current.unitPrice() + " Cantox / unité",
                "§7Tapez le prix dans le chat");
        setItem(15, Material.BARRIER, "§cRetirer le shop",
                "§7Le coffre et son contenu restent");
        if (current.template() != null) {
            setItem(4, current.template());
        }
        addNavigationBar(true, true);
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
        if (slot == 11) {
            String error = manager.setItem(player, live, player.getInventory().getItemInMainHand());
            player.sendMessage(error == null
                    ? "§8[§6RShop§8] §aItem du shop mis à jour."
                    : "§8[§6RShop§8] §c" + error);
            init();
            return;
        }
        if (slot == 13) {
            close();
            plugin.getKingdomShopManager();
            player.sendMessage("§8[§6RShop§8] §7Tapez le prix unitaire en Cantox dans le chat (ou §eannuler§7).");
            plugin.getKingdomShopChat().awaitPrice(player, live);
            return;
        }
        if (slot == 15) {
            new ConfirmDialogUI(plugin, player, "§7Retirer le shop",
                    "Retirer ce shop ? Le contenu du coffre est conservé.", confirmed -> {
                if (confirmed) {
                    manager.unregister(live);
                    player.sendMessage("§8[§6RShop§8] §aShop retiré. Le coffre n'a pas été vidé.");
                }
            }).open();
        }
    }
}
