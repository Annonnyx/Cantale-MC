package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.quests.QuestPeriod;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class QuestMainUI extends BaseUI {

    public QuestMainUI(CantalePlugin plugin, Player player) {
        super(plugin, player, "§8[§6Cantale§8] §7Quêtes", 6);
    }

    private boolean activity=true;
    private int page;
    private final java.util.List<fr.cantale.plugin.quests.GeneratedQuest> rows = new java.util.ArrayList<>();

    @Override
    protected void init() {
        inventory.clear();
        fillEmpty();
        rows.clear();
        setItem(4,Material.WRITABLE_BOOK,activity?"§6Vue par rubrique":"§6Vue par activité",
                "§7Changer la vue du journal");
        setItem(13,Material.ITEM_FRAME,"§6Collections","§7Consulter les paliers");
        if(activity){
            var engine=plugin.getQuestEngine();
            var id=player.getUniqueId();
            var kingdom=plugin.getFactionManager().getPlayerFaction(id);
            for(var period:QuestPeriod.values()){
                rows.addAll(engine.available(id,period));
                if(kingdom!=null)rows.addAll(engine.pool(fr.cantale.plugin.quests.QuestScope.FACTION,period));
            }
            rows.sort(java.util.Comparator.comparing(q->q.objective().name()));
            page=Math.min(page,Math.max(0,(rows.size()-1)/27));
            for(int i=0;i<27 && 27*page+i<rows.size();i++){
                var quest=rows.get(27*page+i);
                boolean solo=quest.scope()==fr.cantale.plugin.quests.QuestScope.SOLO;
                String owner=solo?id.toString():"f:"+kingdom.getId();
                boolean tracked=solo && quest.id().equals(engine.acceptedId(id,quest.period()));
                setItem(18+i,MenuIcons.objective(quest),(tracked?"§6▶ ":"§f")+quest.title(),
                    "§7"+(solo?"Solo":"Royaume")+" · "+quest.period().french(),
                    "§7Progression · "+engine.progress(owner,quest.id())+" / "+quest.amount(),
                    "§eOuvrir cette période");
            }
            if(page>0)setItem(46,Material.ARROW,"§7Page précédente");
            if(27*(page+1)<rows.size())setItem(52,Material.ARROW,"§7Page suivante");
        }
        setItem(11, Material.DIAMOND_SWORD, "§aQuêtes solo",
                "§7Quêtes individuelles",
                "§7Jour, semaine, mois et saison",
                "§eClic pour ouvrir le menu Solo");
        setItem(15, Material.SHIELD, "§bQuêtes de royaume",
                "§7Défis et courses de royaume",
                "§7Jour, semaine, mois et saison",
                "§eClic pour ouvrir le menu Royaume");
        addNavigationBar(true, true);
    }

    @Override
    protected void handleClick(int slot) {
        NavigationManager nav = plugin.getUIManager().getNavigationManager();
        if(slot==4){activity=!activity;init();return;}
        if(slot==13){player.performCommand("collections");return;}
        if(slot==46||slot==52){page=Math.max(0,page+(slot==52?1:-1));init();return;}
        if(activity && slot>=18 && slot<45 && page*27+slot-18<rows.size()){
            var q=rows.get(page*27+slot-18);
            nav.openUI(player,q.scope()==fr.cantale.plugin.quests.QuestScope.SOLO ?
                    new QuestSoloUI(plugin,player,q.period()):new QuestFactionUI(plugin,player,q.period()));
            return;
        }
        if (slot == size - 9) {
            plugin.getUIManager().goBack(player);
            return;
        }
        if (slot == size - 5) {
            close();
            return;
        }
        if (slot == size - 1) {
            open();
            return;
        }
        switch (slot) {
            case 11 -> nav.openUI(player, new QuestCategorySelectUI(plugin, player, fr.cantale.plugin.quests.QuestScope.SOLO));
            case 15 -> nav.openUI(player, new QuestCategorySelectUI(plugin, player, fr.cantale.plugin.quests.QuestScope.FACTION));
            default -> {
            }
        }
    }
}
