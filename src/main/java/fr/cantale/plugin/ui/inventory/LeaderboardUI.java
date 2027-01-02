package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class LeaderboardUI extends BaseUI {

    public LeaderboardUI(CantalePlugin plugin, Player player) {
        super(plugin, player, "§8[§6Cantale§8] §7Classements", 5);
    }

    @Override
    protected void init() {
        fillEmpty();

        setItem(4, Material.BOOK, "§6§lClassements Généraux", "§7Sélectionnez une catégorie à afficher");

        setItem(10, Material.DIAMOND_SWORD, "§c§lTop Kills", "§7Les joueurs ayant éliminé", "§7le plus d'adversaires.", "", "§eCliquez pour voir");
        setItem(12, Material.SKELETON_SKULL, "§4§lTop Morts", "§7Les joueurs ayant péri", "§7le plus grand nombre de fois.", "", "§eCliquez pour voir");
        setIcon(14, MenuIcons.money(), "§6§lTop Richesse", "§7Fortunes publiques uniquement.", "§7Visibilité dans /profile.", "", "§eCliquez pour voir");
        setItem(16, Material.SHIELD, "§b§lTop Royaumes", "§7Les royaumes les plus", "§7riches. Prestige via /top.", "", "§eCliquez pour voir");
        setItem(22,Material.PAPER,"§6Réactions du chat","§7Victoires aux mini-événements");
        setItem(28,Material.IRON_SWORD,"§6Royaumes · PvP","§7Combats et objectifs");
        setItem(30,Material.BRICKS,"§6Royaumes · Build","§7Créations de saison");
        setItem(32,Material.GOLD_INGOT,"§6Royaumes · Économie","§7Score économique");
        setItem(34,Material.CLOCK,"§6Royaumes · Événements","§7Résultats de saison");

        addNavigationBar(true, false);
    }

    @Override
    protected void handleClick(int slot) {
        NavigationManager nav = plugin.getUIManager().getNavigationManager();
        switch (slot) {
            case 10 -> nav.openUI(player, new LeaderboardCategoryUI(plugin, player, "KILLS"));
            case 12 -> nav.openUI(player, new LeaderboardCategoryUI(plugin, player, "DEATHS"));
            case 14 -> nav.openUI(player, new LeaderboardCategoryUI(plugin, player, "RICHEST"));
            case 16 -> nav.openUI(player, new LeaderboardCategoryUI(plugin, player, "FACTIONS"));
            case 28,30,32,34 -> nav.openUI(player,new LeaderboardCategoryUI(plugin,player,
                    "KINGDOM_"+switch(slot){case 28->"PVP";case 30->"BUILD";case 32->"ECO";default->"EVENTS";}));
            case 22 -> nav.openUI(player, new LeaderboardCategoryUI(plugin, player, "CHAT_REACTIONS"));
        }
    }
}
