package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.factions.FactionRank;
import fr.cantale.plugin.factions.permissions.FactionPermission;
import fr.cantale.plugin.factions.permissions.FactionPermissionManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * GUI d'interrupteurs de permissions par grade. Clic simple, utilisable Bedrock.
 */
public class FactionPermsUI extends BaseUI {

    private final Faction faction;
    private FactionRank selected;
    private boolean compare;
    private static final FactionRank[] GRADES={FactionRank.RECRUIT,FactionRank.MEMBER,FactionRank.VETERAN,FactionRank.OFFICER};

    public FactionPermsUI(CantalePlugin plugin, Player player, Faction faction) {
        super(plugin, player, "&8[&6Royaume&8] &7Permissions", 6);
        this.faction = faction;
        this.selected = FactionRank.MEMBER;
    }

    @Override
    protected void init() {
        fillEmpty();
        setRankItem(1, FactionRank.RECRUIT, Material.LEATHER_HELMET);
        setRankItem(2, FactionRank.MEMBER, Material.IRON_HELMET);
        setRankItem(3, FactionRank.VETERAN, Material.GOLDEN_HELMET);
        setRankItem(4, FactionRank.OFFICER, Material.DIAMOND_HELMET);
        setItem(5, Material.NETHERITE_HELMET, "&6Chef", "&7Toutes les permissions", "&8Non modifiable");

        FactionPermissionManager manager = plugin.getFactionPermissionManager();
        setItem(7,Material.BOOK,compare?"§6Vue par grade":"§6Tableau comparatif","§7Conserver le grade sélectionné");
        List<FactionPermission> visible = visiblePermissions();
        for (int i = 0; i < visible.size() && i < 36; i++) {
            FactionPermission perm = visible.get(i);
            boolean on = manager.hasPermission(faction.getId(), selected, perm);
            if(compare) {
                List<String> lines=new ArrayList<>();
                for(var grade:GRADES)lines.add("§f"+grade.getDisplayName()+" · "+
                        (manager.hasPermission(faction.getId(),grade,perm)?"§aOui":"§cNon"));
                lines.add("§6Chef · Oui");
                lines.add("§7Modifier pour "+selected.getDisplayName());
                setItem(9+i,on?Material.LIME_DYE:Material.GRAY_DYE,"§f"+label(perm),lines.toArray(String[]::new));
                continue;
            }
            setItem(9 + i, on ? Material.LIME_DYE : Material.GRAY_DYE,
                    (on ? "&a" : "&c") + label(perm),
                    "&7Grade : &e" + selected.getDisplayName(),
                    on ? "&aActivé" : "&cDésactivé",
                    "&eClic pour basculer");
        }
        addNavigationBar(true, true);
    }

    private void setRankItem(int slot, FactionRank rank, Material material) {
        String mark = rank == selected ? "&a▶ " : "&7";
        setItem(slot, material, mark + rank.getDisplayName(), "&eClic pour éditer ce grade");
    }

    @Override
    protected void handleClick(int slot) {
        if (slot == 7) {compare=!compare;refresh();return;}
        if (slot == 1) {
            selected = FactionRank.RECRUIT;
            refresh();
            return;
        }
        if (slot == 2) {
            selected = FactionRank.MEMBER;
            refresh();
            return;
        }
        if (slot == 3) {
            selected = FactionRank.VETERAN;
            refresh();
            return;
        }
        if (slot == 4) {
            selected = FactionRank.OFFICER;
            refresh();
            return;
        }
        if (slot < 9 || slot >= 45) {
            return;
        }
        if (!faction.isLeader(player.getUniqueId())
                && !plugin.getFactionPermissionManager().hasPermission(faction, player.getUniqueId(), FactionPermission.SET_PERMS)) {
            player.sendMessage("§8[§6Royaume§8] §cSeul le chef modifie la matrice.");
            return;
        }
        List<FactionPermission> visible = visiblePermissions();
        int index = slot - 9;
        if (index < 0 || index >= visible.size()) {
            return;
        }
        FactionPermission perm = visible.get(index);
        boolean next = !plugin.getFactionPermissionManager().hasPermission(faction.getId(), selected, perm);
        FactionRank rank=selected;
        long players=faction.getMembers().stream().filter(id->faction.getMemberRank(id)==rank).count();
        var nav=plugin.getUIManager().getNavigationManager();
        nav.openUI(player,new ConfirmDialogUI(plugin,player,"Permissions · "+rank.getDisplayName(),
                (next?"Activer ":"Désactiver ")+label(perm)+" · "+players+" membre(s) et futurs membres",confirmed->{
            var manager=plugin.getFactionPermissionManager();
            if(confirmed && (plugin.getFactionManager().getPlayerFaction(player.getUniqueId())!=faction ||
                    !manager.hasPermission(faction,player.getUniqueId(),FactionPermission.SET_PERMS) ||
                    manager.hasPermission(faction.getId(),rank,perm)==next ||
                    !manager.setPermission(faction.getId(),rank,perm,next)))
                player.sendMessage("§cModification refusée ou état modifié.");
            nav.goBack(player);
        }));
    }

    private void refresh() {
        inventory.clear();
        init();
    }

    private static List<FactionPermission> visiblePermissions() {
        List<FactionPermission> list = new ArrayList<>();
        for (FactionPermission perm : FactionPermission.values()) {
            if (perm.visibleInMatrix()) {
                list.add(perm);
            }
        }
        return list;
    }

    static String label(FactionPermission perm) {
        return switch (perm) {
            case ADD_CLAIMS -> "Claim";
            case REMOVE_CLAIMS -> "Unclaim";
            case SET_PERMS -> "Modifier les permissions";
            case FACCEPT -> "Inviter";
            case FKICK -> "Expulser";
            case BAN -> "Bannir";
            case UNBAN -> "Débannir";
            case BANK_ADD -> "Déposer en banque";
            case BANK_TAKE -> "Retirer de la banque";
            case CULTURES -> "Fermes publiques";
            case FWARP -> "Warps publics";
            case INFO_BANK -> "Voir la banque";
            case SECRET -> "Secret";
            case RAID -> "Raid";
            case PASDIC -> "Claim renforcé";
            case WAR -> "Guerre / diplomatie";
            case BUILD -> "Poser / casser";
            case CONTAINERS -> "Ouvrir les coffres";
            case SPAWNERS -> "Spawners";
            case HOME_TP -> "Homes : téléportation";
            case HOME_SET -> "Homes : poser / retirer";
            case SHOP -> "Rshop";
        };
    }
}
