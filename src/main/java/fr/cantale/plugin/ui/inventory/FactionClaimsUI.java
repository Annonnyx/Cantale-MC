package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Claim;
import fr.cantale.plugin.factions.Faction;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Liste des claims du royaume. Clic simple = menu d'actions (TP, unclaim, claim renforcé).
 */
public class FactionClaimsUI extends BaseUI {

    private final Faction faction;
    private final List<Claim> claimList = new ArrayList<>();

    public FactionClaimsUI(CantalePlugin plugin, Player player, Faction faction) {
        super(plugin, player, "§8[§6Cantale§8] §7Claims — " + faction.getName(), 6);
        this.faction = faction;
    }

    @Override
    protected void init() {
        fillEmpty();
        claimList.clear();
        claimList.addAll(faction.getClaims());

        setItem(4, Material.GRASS_BLOCK, "§6§lClaims de Royaume",
            "§7" + claimList.size() + "/" + faction.getMaxClaims() + " chunks claimés",
            "§7Prestige : §e" + faction.getPrestige(),
            "",
            "§7▶ Clic §7: actions (TP, unclaim, claim renforcé)");

        int slot = 9;
        for (Claim claim : claimList) {
            if (slot >= 45) break;
            Material mat = claim.isPasdic() ? Material.OBSIDIAN : Material.GRASS_BLOCK;
            setItem(slot, mat, "§e" + claim.getWorld() + " §7(" + claim.getChunkX() + ", " + claim.getChunkZ() + ")",
                "§7Position : §e" + (claim.getChunkX() * 16) + ", " + (claim.getChunkZ() * 16),
                claim.isPasdic() ? "§5🔒 claim renforcé actif" : "§7État : normal",
                "",
                "§7▶ Clic §7: actions");
            slot++;
        }

        if (claimList.isEmpty()) {
            setItem(22, Material.PAPER, "§7Aucun claim",
                "§7Utilisez §e/r claim§7 pour claim",
                "§7le chunk où vous vous trouvez.");
        }

        setItem(48, Material.LIME_WOOL, "§a§l+ Claim ici", "§7/r claim", "§7Claim le chunk où vous êtes");
        setItem(50, Material.MAP, "§eVoir la carte", "§7/r map", "§7Carte inventaire (claim au clic)");
        addNavigationBar(true, true);
    }

    @Override
    protected void handleClick(int slot) {
        if (slot == 45) { plugin.getUIManager().goBack(player); return; }
        if (slot == 49) { close(); return; }
        if (slot == 53) { init(); return; }
        if (slot == 48) { close(); player.performCommand("f claim"); return; }
        if (slot == 50) {
            plugin.getUIManager().getNavigationManager()
                    .openUI(player, new FactionMapUI(plugin, player));
            return;
        }

        int index = slot - 9;
        if (index < 0 || index >= claimList.size()) return;
        Claim claim = claimList.get(index);
        plugin.getUIManager().getNavigationManager()
                .openUI(player, new ClaimActionUI(plugin, player, faction, claim));
    }
}
