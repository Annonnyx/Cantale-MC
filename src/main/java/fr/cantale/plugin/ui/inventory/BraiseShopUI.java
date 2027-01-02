package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.cosmetics.CosmeticDefinition;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import java.util.ArrayList;
import java.util.List;

public final class BraiseShopUI extends BaseUI {
    private final List<CosmeticDefinition> looks=new ArrayList<>(CosmeticDefinition.SEASON_ONE);
    public BraiseShopUI(CantalePlugin plugin,Player player){
        super(plugin,player,"§6Boutique · Couronnes",5);
        looks.addAll(CosmeticDefinition.SEASON_ONE_PREMIUM);
    }
    private final java.util.Set<String> owned=new java.util.HashSet<>();
    private boolean premium;
    private static String label(String id){
        return switch(id){
            case "title_novice"->"Titre · Novice";
            case "title_voyageur"->"Titre · Voyageur";
            case "title_couronne"->"Titre · Couronne";
            case "aura_ember"->"Aura · Braise";
            case "aura_aurora"->"Aura · Aurore";
            case "aura_gilded"->"Aura · Or";
            case "cape_linen"->"Cape · Lin";
            case "cape_banner"->"Cape · Bannière";
            case "cape_royal"->"Cape · Royale";
            default->id;
        };
    }
    private boolean equipped(CosmeticDefinition look){
        var current=plugin.getSeasonPass().look(player.getUniqueId());
        return look.id().equals(current.aura()) || look.id().equals(current.cape()) || look.id().equals(current.titleId());
    }
    private int cost(boolean pass){return plugin.getConfig().getInt(pass?"pass.premium-couronnes":"couronnes.qol-cost",250);}
    @Override protected void init(){
        inventory.clear();
        owned.clear();
        premium=false;
        try(var c=plugin.getDatabaseManager().getConnection();
            var ps=c.prepareStatement("SELECT cosmetic_id FROM player_cosmetics WHERE uuid=?")){
            ps.setString(1,player.getUniqueId().toString());
            try(var rs=ps.executeQuery()){while(rs.next())owned.add(rs.getString(1));}
            premium=fr.cantale.plugin.cosmetics.SeasonPassRepository.hasPremium(c,player.getUniqueId());
        } catch(java.sql.SQLException e){player.sendMessage("§cGarde-robe indisponible.");}
        setItem(4,Material.GOLD_INGOT,"§6"+plugin.getCouronnesManager().getBalance(player.getUniqueId())+" Couronnes",
                "§7Cosmétiques et confort · paiements réels fermés");
        setItem(10,Material.NETHER_STAR,"§6Pass premium",premium?"§aActif":"§d"+cost(true)+" Couronnes","§7Débloquer la piste cosmétique");
        setItem(12,Material.CLOCK,"§6Confort · "+plugin.getConfig().getInt("couronnes.qol-days",30)+" jours",
                "§d"+cost(false)+" Couronnes","§7Les jours restants sont conservés");
        setItem(14,Material.SUNFLOWER,"§6Roulette","§7Voir les tirages et recevoir les gains");
        setItem(16,Material.PAPER,"§6Ticket d’or","§7Demande au staff après confirmation");
        setItem(31,Material.BOOK,"§eObjets en jeu et extensions","§7Consulter le guide");
        setItem(32,Material.EXPERIENCE_BOTTLE,"§eMon pass","§7XP, paliers et apparence");
        for(int i=0;i<looks.size();i++){
            var look=looks.get(i);
            setItem(18+i,switch(look.kind()){
                case CAPE -> Material.LEATHER_CHESTPLATE;
                case AURA -> Material.BLAZE_POWDER;
                default -> Material.NAME_TAG;
            },"§f"+label(look.id()),equipped(look)?"§aÉquipé · retirer":owned.contains(look.id())?"§eÉquiper":
                    look.tier()==0?"§dPass premium":"§7Palier "+look.tier(),
                "§7Aperçu au survol dans Braise");
        }
        addNavigationBar(true,true);
        fillEmpty();
    }
    @Override protected void handleClick(int slot){
        var nav=plugin.getUIManager().getNavigationManager();
        if(slot==31){nav.openUI(player,new CustomShopUI(plugin,player));return;}
        if(slot==10 && premium)return;
        if(slot>=18 && slot<18+looks.size()){
            var look=looks.get(slot-18);
            if(!owned.contains(look.id())){player.sendMessage("§7Débloque cette apparence dans le pass.");return;}
            if(equipped(look))plugin.getSeasonPass().unequip(player,look.kind());
            else plugin.getSeasonPass().equip(player,look.id());
            init();
            return;
        }
        if(slot==14 || slot==32){
            close();
            player.performCommand(slot==14?"boutique roulette":"pass");
            return;
        }
        if(slot!=10 && slot!=12 && slot!=16)return;
        int expected=cost(slot==10);
        nav.openUI(player,new ConfirmDialogUI(plugin,player,"Confirmation",
                slot==16?"Transmettre la demande au staff ?":"Dépenser "+expected+" Couronnes ?",ok->{
            if(ok && (slot==16 || expected==cost(slot==10)))
                player.performCommand(slot==10?"pass premium":slot==12?"boutique qol":"boutique ticket");
            nav.goBack(player);
        }));
    }
}
