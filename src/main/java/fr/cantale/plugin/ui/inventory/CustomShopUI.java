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
        long cantox = plugin.getEconomyManager() == null ? 0
                : (long) plugin.getEconomyManager().getBalance(player);
        setItem(4, Material.NETHER_STAR, "§d§lItems custom",
                "§7Objets de jeu et extensions de prestige",
                "§7Cantox : §e" + cantox,
                "§7Slots perso : prestige max",
                "§7Slots royaume : officier+, R5, banque");
        int count = Math.min(SLOTS.length, entries.size());
        for (int i = 0; i < count; i++) {
            CustomShopCatalog.Entry entry = entries.get(i);
            if (entry.kind()==CustomShopCatalog.Kind.CUSTOM_ITEM || entry.kind()==CustomShopCatalog.Kind.CRATE) {
                setIcon(SLOTS[i],MenuIcons.shop(entry),"§f"+entry.name(),"§6À obtenir en jouant",
                        "§7Quêtes, récompenses ou échanges entre joueurs.","§eConsulter le guide");
                continue;
            }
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
            if (entry.kind()==CustomShopCatalog.Kind.CUSTOM_ITEM || entry.kind()==CustomShopCatalog.Kind.CRATE) {
                player.sendMessage("§6Guide · https://cantale.world/wiki/items");
                return;
            }
            var nav=plugin.getUIManager().getNavigationManager();
            nav.openUI(player,new ConfirmDialogUI(plugin,player,"Extension de prestige",
                    entry.name()+" · "+priceLine(entry),ok->{
                if(ok){
                    String error=plugin.getCustomShopService()==null?"Boutique indisponible.":
                            plugin.getCustomShopService().buy(player,entry);
                    player.sendMessage(error==null?"§aExtension achetée · "+entry.name():"§c"+error);
                }
                nav.goBack(player);
            }));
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
