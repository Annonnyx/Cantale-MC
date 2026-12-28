package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.factions.FactionWarp;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Actions warp en clic simple : téléporter, supprimer (officier+).
 */
public class WarpActionUI extends BaseUI {

    private final FactionWarp warp;
    private final boolean canManage;

    public WarpActionUI(CantalePlugin plugin, Player player, Faction faction, FactionWarp warp, boolean canManage) {
        super(plugin, player, "§8[§6Cantale§8] §7Warp §e" + warp.getName(), 3);
        this.warp = warp;
        this.canManage = canManage;
    }

    @Override
    protected void init() {
        fillEmpty();
        setItem(4, Material.COMPASS, "§6§l" + warp.getName(),
                "§7Royaume : §e" + warp.getFactionName(),
                "§7/rw " + warp.getName());
        setItem(11, Material.ENDER_PEARL, "§a§lTéléporter",
                "§7/rw " + warp.getName());
        if (canManage) {
            setItem(15, Material.BARRIER, "§c§lSupprimer",
                    "§7Retirer ce warp public");
        } else {
            setItem(15, Material.PAPER, "§7Suppression",
                    "§7Officiers et chef uniquement");
        }
        addNavigationBar(true, false);
    }

    @Override
    protected void handleClick(int slot) {
        if (slot == 11) {
            close();
            player.performCommand("rw " + warp.getName());
            return;
        }
        if (slot == 15 && canManage) {
            plugin.getUIManager().getNavigationManager().openUI(player,
                    new ConfirmDialogUI(plugin, player, "§7Supprimer le warp",
                            "Supprimer le warp public " + warp.getName() + " ?",
                            confirmed -> {
                                if (confirmed) plugin.getFactionWarpManager().delete(player, warp.getName());
                            }));
        }
    }
}
