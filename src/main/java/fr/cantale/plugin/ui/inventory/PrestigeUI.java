package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.prestige.PrestigePromotion;
import fr.cantale.plugin.prestige.PrestigeRules;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public final class PrestigeUI extends BaseUI {
    private PrestigePromotion.Requirement offer;
    private boolean confirming;

    public PrestigeUI(CantalePlugin plugin, Player player) {
        super(plugin, player, "§6Cantale §8· Prestige personnel", 6);
    }

    private String progress(long value, int goal) {
        return (value >= goal ? "§a✓ " : "§e") + value + " / " + goal;
    }

    @Override protected void init() {
        inventory.clear();
        fillEmpty();
        var id = player.getUniqueId();
        var state = plugin.getPrestigeManager().status(id);
        addNavigationBar(true, true);
        if (state == null) {
            offer = null;
            setItem(22, Material.REDSTONE, "§cPrestige indisponible");
            return;
        }
        if (offer != state.next()) confirming = false;
        offer = state.next();
        setIcon(4, MenuIcons.model(Material.NETHER_STAR, 8100), "§6Prestige P" + state.tier(),
                "§7Points gagnés · §f" + state.total(), "§7Les points excédentaires sont conservés.");
        var kingdom = plugin.getFactionManager().getPlayerFaction(id);
        if (kingdom != null) setItem(40, Material.SHIELD, "§6Royaume R" + PrestigeRules.kingdomTier(kingdom.getPrestige()),
                "§7Progression indépendante · " + kingdom.getPrestige() + " points",
                "§7" + kingdom.getMaxClaims() + " claims autorisés");
        if (offer == null) {
            setItem(22, Material.BEACON, "§aPrestige maximum atteint");
            return;
        }
        var categories = plugin.getCollectionManager().qualified(id, offer.collectionTier());
        setItem(10, Material.EXPERIENCE_BOTTLE, "§6Points requis", progress(state.total(), offer.points()),
                "§7/daily · Quêtes solo · Parrainage");
        setIcon(12, MenuIcons.money(), "§6Prix en Cantox", progress(state.balance(), offer.cost()),
                "§7Prélevé uniquement à la confirmation.");
        setItem(14, Material.DIAMOND, "§bQuêtes rares terminées", progress(state.rare(), offer.rare()),
                "§7Clic pour consulter les quêtes");
        setItem(16, Material.ITEM_FRAME, "§6Collections au palier " + offer.collectionTier(),
                progress(categories.size(), offer.categories()), "§7Une entrée suffit par catégorie.",
                "§7" + String.join(", ", categories), "§eClic pour ouvrir les collections");
        boolean ready = state.ready(categories.size());
        if (!ready) confirming = false;
        setItem(31, ready ? Material.LIME_DYE : Material.GRAY_DYE,
                (ready ? "§a" : "§7") + (confirming ? "Confirmer " : "Passer ") + "P" + offer.tier(),
                "§6−" + offer.cost() + " Cantox §d+" + offer.crowns() + " Couronnes",
                "§7Ventes par jour · " + PrestigeRules.dailySellValueCap(offer.points()) + " Cantox",
                switch (offer.tier()) {
                    case 3 -> "§bDébloque /feed";
                    case 6 -> "§bDébloque /fly et les achats de slots perso";
                    default -> "§7Les autres critères restent acquis.";
                },
                ready ? (confirming ? "§eConfirmer le paiement" : "§eVérifier avant de payer") : "§cConditions incomplètes");
        if (confirming) setItem(33, Material.RED_DYE, "§cAnnuler");
    }

    @Override protected void handleClick(int slot) {
        var nav = plugin.getUIManager().getNavigationManager();
        if (slot == 40) { player.performCommand("r prestige"); return; }
        if (slot == 14) { nav.openUI(player, new QuestMainUI(plugin, player)); return; }
        if (slot == 16) { nav.openUI(player, new CollectionMainUI(plugin, player)); return; }
        if (slot == 31 && offer != null && confirming) {
            confirming = false;
            player.sendMessage(plugin.getPrestigeManager().promote(player.getUniqueId(), offer)
                    ? "§aPrestige P" + offer.tier() + " atteint ! §6−" + offer.cost() + " Cantox §d+" + offer.crowns() + " Couronnes"
                    : "§cAchat refusé. Vérifie les conditions et ton solde.");
        } else confirming = slot == 31;
        init();
    }
}
