package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.factions.FactionWarp;
import fr.cantale.plugin.factions.FactionWarpManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Warps de faction publics (FW). Clic gauche = TP, clic droit = supprimer (officiers+).
 */
public class FactionWarpsUI extends BaseUI {

    private final Faction faction;
    private final List<FactionWarp> warps = new ArrayList<>();
    private final boolean canManage;

    public FactionWarpsUI(CantalePlugin plugin, Player player, Faction faction) {
        super(plugin, player, "§8[§6Cantale§8] §7Warps — " + faction.getName(), 6);
        this.faction = faction;
        this.canManage = plugin.getFactionWarpManager().canManage(player, faction);
    }

    @Override
    protected void init() {
        fillEmpty();
        warps.clear();
        warps.addAll(plugin.getFactionWarpManager().getByFaction(faction.getId()));

        setItem(4, Material.ENDER_PEARL, "§6§lWarps publics (FW)",
            "§7" + warps.size() + "/" + faction.getMaxWarps() + " warps",
            "§7Quota selon le prestige du royaume",
            "§7Tout le serveur : §e/rw <nom>",
            "§7▶ Clic §7: actions (TP, supprimer)");

        int slot = 9;
        for (FactionWarp warp : warps) {
            if (slot >= 45) break;
            setItem(slot, Material.COMPASS, "§e" + warp.getName(),
                "§7Royaume : §e" + warp.getFactionName(),
                "§7▶ Clic §7: actions (/rw " + warp.getName() + ")");
            slot++;
        }

        if (warps.isEmpty()) {
            setItem(22, Material.PAPER, "§7Aucun warp public",
                "§7Officiers : §e/rw create <nom>",
                "§7dans un claim du royaume.");
        }

        if (canManage) {
            setItem(48, Material.LIME_WOOL, "§a§l+ Créer un warp",
                "§7/rw create <nom>",
                "§7Dans un claim, officiers+",
                "§7Cliquez puis tapez le nom");
            setItem(50, Material.RED_WOOL, "§c§lSupprimer",
                "§7Clic sur un warp puis Supprimer",
                "§7ou §e/rw delete <nom>");
        } else {
            setItem(48, Material.GRAY_WOOL, "§cCréer un warp",
                "§7Officiers et chef uniquement",
                "§7/rw create <nom>");
        }
        setItem(47, Material.BOOK, "§eListe du serveur",
            "§7/rw",
            "§7Tous les warps de royaume publics");
        addNavigationBar(true, true);
    }

    @Override
    protected void handleClick(int slot) {
        handleClick(slot, null);
    }

    @Override
    protected void handleClick(int slot, InventoryClickEvent event) {
        if (slot == 45) { plugin.getUIManager().goBack(player); return; }
        if (slot == 49) { close(); return; }
        if (slot == 53) { init(); return; }
        if (slot == 47) {
            close();
            player.performCommand("rw");
            return;
        }
        if (slot == 48) {
            close();
            if (!canManage) {
                player.sendMessage(FactionWarpManager.PREFIX + "§cSeuls les officiers et le chef peuvent créer un warp.");
                return;
            }
            player.sendMessage(FactionWarpManager.PREFIX + "§7Placez-vous dans un claim puis tapez §e/rw create <nom>§7.");
            player.sendMessage(Component.text("§e[Cliquer pour préremplir /rw create ]")
                    .clickEvent(ClickEvent.suggestCommand("/rw create ")));
            return;
        }
        if (slot == 50) {
            player.sendMessage(FactionWarpManager.PREFIX + "§7Clic sur un warp puis Supprimer, ou tapez §e/rw delete <nom>§7.");
            return;
        }

        int index = slot - 9;
        if (index < 0 || index >= warps.size()) return;
        FactionWarp warp = warps.get(index);
        plugin.getUIManager().getNavigationManager().openUI(player,
                new WarpActionUI(plugin, player, faction, warp, canManage));
    }
}
