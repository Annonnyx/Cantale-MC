package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.prestige.KingdomPromotion;
import fr.cantale.plugin.prestige.PrestigeRules;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public final class KingdomPrestigeUI extends BaseUI {
    private final int kingdom;
    private KingdomPromotion.Step offer;
    private boolean confirming;

    public KingdomPrestigeUI(CantalePlugin plugin, Player player, int id) {
        super(plugin, player, "§6Cantale §8· Prestige du royaume", 6);
        kingdom = id;
    }

    private String progress(long total, int goal) {
        return (total >= goal ? "§a✓ " : "§e") + total + " / " + goal;
    }

    @Override protected void init() {
        inventory.clear();
        fillEmpty();
        addNavigationBar(true, true);
        var faction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        var state = faction == null || faction.getId() != kingdom ? null : plugin.getPrestigeManager().kingdom(kingdom);
        if (state == null) {
            offer = null;
            setItem(22, Material.REDSTONE, "§cRoyaume indisponible");
            return;
        }
        if (offer != state.next()) confirming = false;
        offer = state.next();
        setIcon(4, MenuIcons.model(Material.NETHER_STAR, 8100), "§6" + faction.getName() + " · R" + state.tier(),
                "§7Points cumulés · §f" + state.total(), "§7Claims · " + state.claims() + " / " + faction.getMaxClaims(),
                "§7Homes · " + faction.getMaxHomes() + "  Warps · " + faction.getMaxWarps());
        if (offer == null) { setItem(22, Material.BEACON, "§aRang maximum atteint"); return; }
        setItem(10, Material.EXPERIENCE_BOTTLE, "§6Prestige du royaume", progress(state.total(), offer.points()),
                "§7Une quête de royaume gagnée rapporte 50 points.");
        setIcon(12, MenuIcons.money(), "§6Banque du royaume", plugin.getFactionPermissionManager()
                .hasPermission(faction,player.getUniqueId(),fr.cantale.plugin.factions.permissions.FactionPermission.INFO_BANK)
                ? progress((long) state.bank(), offer.cost()) : "§7Solde privé",
                "§7Paiement en Cantox à la confirmation.");
        setItem(14, Material.GRASS_BLOCK, "§6Territoire", progress(state.claims(), offer.claims()), "§7Chunks revendiqués");
        setItem(16, Material.WRITABLE_BOOK, "§6Quêtes longues gagnées", progress(state.longWins(), offer.longWins()),
                "§7Semaine, mois et saison · clique pour les quêtes");
        boolean leader = state.leader().equals(player.getUniqueId());
        boolean ready = state.ready() && leader;
        if (!ready) confirming = false;
        setItem(31, ready ? Material.LIME_DYE : Material.GRAY_DYE,
                "§6" + (confirming ? "Confirmer le paiement pour R" : "Passer R") + offer.tier(),
                "§e−" + offer.cost() + " Cantox de la banque",
                "§7Claims · " + PrestigeRules.maxClaims(offer.points()) + "  Homes · " + PrestigeRules.maxHomes(offer.points()),
                "§7Warps · " + PrestigeRules.maxWarps(offer.points()) + "  Boutiques · " + PrestigeRules.maxRshops(offer.points()),
                !leader ? "§cSeul le chef peut payer." : !ready ? "§cConditions incomplètes" : "§aClique pour continuer");
        if (confirming) setItem(33, Material.RED_DYE, "§cAnnuler");
    }

    @Override protected void handleClick(int slot) {
        if (slot == 16) {
            plugin.getUIManager().getNavigationManager().openUI(player, new QuestMainUI(plugin, player));
            return;
        }
        if (slot == 31 && confirming && offer != null) {
            confirming = false;
            player.sendMessage(plugin.getPrestigeManager().promoteKingdom(player, kingdom, offer.tier())
                    ? "§aRoyaume promu R" + offer.tier() + " · §6−" + offer.cost() + " Cantox en banque"
                    : "§cAchat refusé. Vérifie ton rôle, les objectifs et la banque.");
        } else confirming = slot == 31;
        init();
    }
}
