package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.factions.FactionManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class FactionMainUI extends BaseUI {

    public FactionMainUI(CantalePlugin plugin, Player player) {
        super(plugin, player, "§8[§6Cantale§8] §7Royaume", 6);
    }

    @Override
    protected void init() {
        inventory.clear();
        fillEmpty();
        FactionManager fm = plugin.getFactionManager();
        Faction faction = fm.getPlayerFaction(player.getUniqueId());

        if (faction == null) {
            setItem(4, Material.SHIELD, "§6§lPas de Royaume", "§7Construis ton premier territoire dans le monde Build.");
            setItem(20, Material.LIME_WOOL, "§aCréer un Royaume", "§7Gratuit · " + (plugin.getConfigManager().getMinMembersCreate() == 1 ? "création solo" : plugin.getConfigManager().getMinMembersCreate() + " joueurs"), "§7Cliquez pour créer");
            setItem(24, Material.BOOK, "§eRejoindre un Royaume", "§7Voir les invitations");
        } else {
            boolean visible=plugin.getFactionPermissionManager().hasPermission(faction,player.getUniqueId(),
                    fr.cantale.plugin.factions.permissions.FactionPermission.INFO_BANK);
            String treasury=visible ? "§6"+(int)faction.getBalance()+" Cantox" : "§8Privée";
            try(var conn=plugin.getDatabaseManager().getConnection()){
                var state=fr.cantale.plugin.database.TerritoryLedger.state(conn,faction.getId());
                if(state!=null && state.overdue()) {
                    long minutes=Math.max(0,(state.due()-java.time.Instant.now().getEpochSecond()+59)/60);
                    setItem(5,Material.CLOCK,state.suspended()?"§cExpansion suspendue":"§eGrâce fiscale",
                            "§7Prochaine échéance dans "+minutes/60+" h "+minutes%60+" min",
                            "§7Déposez des Cantox dans la banque.");
                }
            }catch(java.sql.SQLException ex){ setItem(5,Material.CLOCK,"§7Échéance indisponible"); }
            setItem(4, Material.SHIELD, "§6§l" + faction.getName(),
                "§7Membres: §e" + faction.getMemberCount(),
                "§7Claims: §e" + faction.getClaimCount(),
                "§7Banque: " + treasury,
                "§7Prestige: §e" + faction.getPrestige());

            setItem(11, Material.PLAYER_HEAD, "§eMembres", "§7Voir / gérer les membres", "§7Promote, demote, kick");
            setItem(12, Material.GRASS_BLOCK, "§eClaims", "§7Liste des chunks claimés", "§7TP et unclaim");
            setIcon(13, MenuIcons.money(), "§eBanque", "§7Déposer / Retirer", "§7Solde : " + treasury);
            setIcon(14, MenuIcons.model(Material.NETHER_STAR, 8100), "§bPrestige du royaume",
                    "§7Rang actuel · §bR" + fr.cantale.plugin.prestige.PrestigeRules.kingdomTier(faction.getPrestige()),
                    "§7Claims / homes / warps / rshop",
                    "§8Aussi : §7/r prestige");
            setItem(19, Material.CHEST, "§eShops de royaume",
                    "§7Coffres mono-item",
                    "§7/rshop create · clic = achat");
            setItem(15, Material.BOOK, "§ePermissions", "§7Voir les permissions par grade");
            setItem(16, Material.ENDER_PEARL, "§eSpawn", "§7TP au spawn royaume");
            setItem(17, Material.MAP, "§eCarte", "§7Carte des claims");
            setItem(18, Material.COMPASS, "§eWarps publics",
                    "§7Téléportations publiques",
                    "§7/rw create · /rw delete · /rw");

            setItem(20, Material.LIME_WOOL, "§aInviter", "§7Envoyer une invitation");
            setItem(21, Material.ANVIL, "§ePromouvoir / Rétrograder", "§7Gérer les grades");
            setItem(22, Material.RED_WOOL, "§cQuitter", "§7Attention ! Action définitive");
            setItem(23, Material.TNT, "§cSupprimer", "§7Leader uniquement");
            setItem(24, Material.WRITABLE_BOOK, "§bQuêtes de royaume",
                    "§7Courses partagées", "§7/quetes royaume");
        }

        addNavigationBar(true, false);
    }

    @Override
    protected void handleClick(int slot) {
        if (slot == 45) {
            plugin.getUIManager().goBack(player);
            return;
        }
        if (slot == 49) {
            close();
            return;
        }

        FactionManager fm = plugin.getFactionManager();
        Faction faction = fm.getPlayerFaction(player.getUniqueId());

        NavigationManager nav = plugin.getUIManager().getNavigationManager();

        if (faction == null) {
            switch (slot) {
                case 20 -> { close(); player.sendMessage("§8[§6Cantale§8] §7Utilisez §e/r create <nom>§7 pour créer votre royaume."); }
                case 24 -> { close(); player.sendMessage("§eVérifiez vos invitations avec §e/r accept§7."); }
            }
        } else {
            switch (slot) {
                case 11 -> nav.openUI(player, new FactionMembersUI(plugin, player, faction));
                case 12 -> nav.openUI(player, new FactionClaimsUI(plugin, player, faction));
                case 13 -> nav.openUI(player, new FactionBankUI(plugin, player, faction));
                case 14 -> { close(); player.performCommand("r prestige"); }
                case 19 -> { close(); player.performCommand("rshop list"); }
                case 15 -> { close(); player.performCommand("f perms"); }
                case 16 -> { close(); player.performCommand("f spawn"); }
                case 17 -> nav.openUI(player, new FactionMapUI(plugin, player));
                case 18 -> nav.openUI(player, new FactionWarpsUI(plugin, player, faction));
                case 20 -> nav.openUI(player, new PlayerSelectorUI(plugin, player, "§7Inviter un joueur", target -> {
                    player.performCommand("f invite " + target.getName());
                }, title));
                case 21 -> nav.openUI(player, new FactionMembersUI(plugin, player, faction));
                case 22 -> nav.openUI(player, new ConfirmDialogUI(plugin, player, "§7Quitter le royaume", "Voulez-vous vraiment quitter " + faction.getName() + " ?", confirmed -> {
                    if (confirmed) player.performCommand("f leave");
                }));
                case 23 -> nav.openUI(player, new ConfirmDialogUI(plugin, player, "§7Supprimer le royaume", "Voulez-vous vraiment SUPPRIMER " + faction.getName() + " ? Cette action est IRRÉVERSIBLE.", confirmed -> {
                    if (confirmed) player.performCommand("f disband");
                }));
                case 24 -> nav.openUI(player, new QuestFactionUI(plugin, player));
            }
        }
    }
}
