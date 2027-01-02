package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class MainMenuUI extends BaseUI {

    public MainMenuUI(CantalePlugin plugin, Player player) {
        super(plugin, player, "§8[§6Cantale§8] §7Menu Principal", 6);
    }

    @Override
    protected void init() {
        fillEmpty();

        setItem(4, Material.NETHER_STAR, "§6§lCANTALE", "§7Saison 1", "§7Paper 26.3");

        // Ligne 2
        setItem(10, Material.EMERALD, "§eMarché du serveur", "§7Acheter / Vendre au shop", "§7Plancher de prix garanti");
        setItem(11, Material.SHIELD, "§eRoyaumes", "§7Gérer votre royaume", "§7Claims, membres, banque");
        setIcon(12, MenuIcons.money(), "§eÉconomie", "§7Balance, paiements", "§7Cantox: §6" + (int) plugin.getEconomyManager().getBalance(player));
        setItem(13, Material.EMERALD, "§eHôtel des ventes", "§7Acheter / Vendre");
        setItem(14, Material.RED_BED, "§eHomes", "§7Téléportation personnelle");
        setItem(15, Material.ENDER_PEARL, "§eWarps", "§7Téléportation publique");
        setItem(16, Material.COMPASS, "§eMondes", "§7Hub, Build, Ressources, Warzone", "§7/mondes");

        // Ligne 3
        setItem(20, Material.PLAYER_HEAD, "§eProfil", "§7Votre profil complet");
        setItem(21, Material.BOOK, "§eClassements", "§7Classements");
        setItem(22, Material.PAPER, "§eVote", "§7Voter pour le serveur");
        setItem(23, Material.SKELETON_SKULL, "§eWanted", "§7Système de primes");
        setItem(24, Material.BOOK, "§eÉchange", "§7/trade <pseudo> · échange après acceptation");
        setIcon(25, MenuIcons.custom(fr.cantale.plugin.custom.CustomItemType.PICKANTAXE_DIAMOND_3X3), "§eObjets spéciaux", "§7Pickantaxes, Cantaxes...");

        // Ligne 4
        setItem(29, Material.CHEST, "§eCoffres Privés", "§7/pc /pc2 /ec");
        if (canModerate()) {
            var action = traceAction();
            setItem(30, Material.DIAMOND_SWORD, action.title, "§f" + action.warning,
                    "§7" + action.detail, "§eConfirmation requise");
        }
        if(player.hasPermission("cantale.admin"))setItem(31, Material.COMMAND_BLOCK, "§eAdmin", "§7Panneau administrateur");
        setItem(32, Material.NETHER_STAR, "§eGrades", "§7Grades VIP / Chèvre");
        if(player.hasPermission("cantale.admin"))setItem(33, Material.REPEATER, "§ePermissions", "§7Gérer les permissions");
        setItem(34, Material.COMPASS, "§eLiaison de compte", "§7Lier compte Discord/Site");

        // Ligne 5 — sous Profil / Vote
        setItem(38, Material.WRITABLE_BOOK, "§eQuêtes",
                "§7Journalières, hebdo, saison", "§7Courses de royaume");
        setItem(40, Material.ITEM_FRAME, "§eCollections",
                "§7Paliers long terme", "§7Minage, farming, combat");

        setIcon(42, MenuIcons.model(Material.NETHER_STAR, 8100), "§6Prestige",
                "§7Conditions et passage au palier suivant");
        setItem(39, Material.ENDER_CHEST, "§6Réserve", "§7Retirer les récompenses en attente");
        setItem(41, Material.CLOCK, "§6Événements", "§7Programme et inscriptions");
        setItem(43, Material.GOLD_INGOT, "§6Boutique", "§7Cosmétiques, pass et confort");
        addNavigationBar(false, false);
    }

    private boolean canModerate() {
        return player.hasPermission("cantale.admin") || player.hasPermission("cantale.moderator");
    }

    private TraceAction traceAction() {
        return TraceAction.forState(plugin.getModerationCommand().getTraceManager().isInTrace(player.getUniqueId()));
    }

    @Override
    protected void handleClick(int slot) {
        NavigationManager nav = plugin.getUIManager().getNavigationManager();
        switch (slot) {
            case 10 -> nav.openUI(player, new ShopMainUI(plugin, player));
            case 11 -> nav.openUI(player, new FactionMainUI(plugin, player));
            case 12 -> nav.openUI(player, new EconomyUI(plugin, player));
            case 13 -> { close(); player.performCommand("ah"); }
            case 14 -> { close(); player.performCommand("home"); }
            case 15 -> { close(); player.performCommand("warp"); }
            case 16 -> nav.openUI(player, new MondesUI(plugin, player));
            case 20 -> nav.openUI(player, new ProfileUI(plugin, player));
            case 21 -> nav.openUI(player,new LeaderboardUI(plugin,player));
            case 22 -> { close(); player.performCommand("vote"); }
            case 23 -> { close(); player.performCommand("wanted list"); }
            case 24 -> { close(); player.performCommand("trade"); }
            case 25 -> { close(); player.performCommand("shop custom"); }
            case 29 -> { close(); player.performCommand("pc"); }
            case 30 -> {
                if (!canModerate()) return;
                var proposed = traceAction();
                nav.openUI(player, new ConfirmDialogUI(plugin, player, proposed.title, proposed.warning, accepted -> {
                    if (!accepted) {
                        nav.goBack(player);
                        return;
                    }
                    // /moderation est une bascule. Ne jamais inverser une décision devenue obsolète.
                    if (canModerate() && proposed == traceAction()) player.performCommand("moderation");
                    else player.sendMessage("§eÉtat ou accès modifié. Rouvre le menu.");
                }));
            }
            case 31 -> {
                if (player.hasPermission("cantale.admin")) { close(); player.performCommand("admin"); }
                else player.sendMessage("§cPermission refusée.");
            }
            case 32 -> { close(); player.sendMessage("§8[§6Cantale§8] §7Vous êtes §e" + plugin.getRankManager().getRank(player).name() + "§7. Les autres grades sont en boutique."); }
            case 33 -> { close(); player.performCommand("perm list"); }
            case 34 -> { close(); player.performCommand("link"); }
            case 38 -> nav.openUI(player, new QuestMainUI(plugin, player));
            case 40 -> plugin.getCollectionManager().syncDerived(player.getUniqueId(), () ->
                    nav.openUI(player, new CollectionMainUI(plugin, player)));
            case 42 -> nav.openUI(player, new PrestigeUI(plugin, player));
            case 39 -> nav.openUI(player,new RewardReserveUI(plugin,player));
            case 41 -> { close(); player.performCommand("events"); }
            case 43 -> { close(); player.performCommand("boutique"); }
            case 49 -> close();
        }
    }
}
