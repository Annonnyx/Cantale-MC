package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public final class EventsUI extends BaseUI {
    private static final java.util.Set<org.bukkit.inventory.Inventory> menus=
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    public static boolean isMenu(org.bukkit.inventory.Inventory inv){return menus.contains(inv);}
    public EventsUI(CantalePlugin plugin,Player player){super(plugin,player,"§6Événements",4);}
    @Override protected void init(){
        menus.add(inventory);
        inventory.clear();
        var games=plugin.getMinigameManager();
        setItem(4,Material.CLOCK,games.isActive()?"§6"+games.currentType().french():"§6Programme",
                "§7"+games.statusLine(),"§7Mercredi, vendredi, dimanche · 20 h 30 Paris","§7Tournois le week-end");
        if(games.isInEvent(player.getUniqueId())){
            setItem(13,Material.OAK_DOOR,"§6Quitter","§7Score · "+games.score(player.getUniqueId()),"§7Retrouver ton équipement");
        } else {
            setItem(10,Material.COMPASS,"§6Points ouverts","§7Accès aux destinations");
            if(games.isActive()){
                setItem(12,Material.IRON_SWORD,"§6Participer","§7"+games.statusLine(),"§7Équipement restauré à la sortie");
                setItem(14,Material.SPYGLASS,"§6Regarder","§7Mode spectateur");
            }
            setItem(16,Material.PAPER,"§6Paris","§7Consulter les cotes");
        }
        addNavigationBar(true,true);
    }
    @Override protected void handleClick(int slot){
        String command=switch(slot){
            case 10->"points"; case 12->"join"; case 13->"leave"; case 14->"spectate"; case 16->"pari info"; default->null;
        };
        if(command!=null && inventory.getItem(slot)!=null) {
            org.bukkit.Bukkit.getScheduler().runTask(plugin,()->{
                if(!player.isOnline() || player.getOpenInventory().getTopInventory()!=inventory) return;
                close();
                player.performCommand("events "+command);
            });
        }
    }
}
