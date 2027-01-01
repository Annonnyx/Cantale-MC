package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.shop.CustomShopCatalog;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Catégorie shop « Items custom ». Clic simple, utilisable Bedrock.
 */
public class CustomShopUI extends BaseUI {

    private static final int[] SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final CantalePlugin plugin;
    private final List<CustomShopCatalog.Entry> entries = CustomShopCatalog.entries();

    public CustomShopUI(CantalePlugin plugin, Player player) {
        super(plugin, player, "§8[§6Cantale§8] §7Items custom", 6);
        this.plugin = plugin;
    }

    @Override
    protected void init() {
        fillEmpty();
        int crowns = plugin.getCouronnesManager() == null ? 0
                : plugin.getCouronnesManager().getBalance(player.getUniqueId());
        long cantox = plugin.getEconomyManager() == null ? 0
                : (long) plugin.getEconomyManager().getBalance(player);
        setItem(4, Material.NETHER_STAR, "§d§lItems custom",
                "§7Couronnes : §d" + crowns,
                "§7Cantox : §e" + cantox,
                "§7Slots perso : prestige max",
                "§7Slots royaume : officier+, R5, banque");
        int count = Math.min(SLOTS.length, entries.size());
        for (int i = 0; i < count; i++) {
            CustomShopCatalog.Entry entry = entries.get(i);
            List<String> lore = new ArrayList<>();
            lore.add(priceLine(entry));
            for (String line : entry.lore()) {
                lore.add("§7" + line);
            }
            lore.add("§eClic pour acheter");
            setIcon(SLOTS[i], MenuIcons.shop(entry), "§f" + entry.name(), lore.toArray(String[]::new));
        }
        addNavigationBar(true, true);
    }

    @Override
    protected void handleClick(int slot) {
        for (int i = 0; i < SLOTS.length && i < entries.size(); i++) {
            if (SLOTS[i] != slot) {
                continue;
            }
            CustomShopCatalog.Entry entry = entries.get(i);
            String error = plugin.getCustomShopService() == null
                    ? "Shop indisponible."
                    : plugin.getCustomShopService().buy(player, entry);
            if (error != null) {
                player.sendMessage("§8[§6Cantale§8] §c" + error);
            } else {
                player.sendMessage("§8[§6Cantale§8] §aAcheté : §e" + entry.name() + "§a.");
            }
            init();
            return;
        }
    }

    private static String priceLine(CustomShopCatalog.Entry entry) {
        return switch (entry.pay()) {
            case COURONNES -> "§d" + entry.price() + " Couronnes";
            case CANTOX -> "§e" + entry.price() + " Cantox";
            case BANK -> "§6" + entry.price() + " Cantox banque";
        };
    }
}
