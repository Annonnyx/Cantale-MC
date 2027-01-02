package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.crate.RewardReserve;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.List;

/** Le coffre contient exclusivement des copies d'affichage. Aucune opération vanilla n'est autorisée. */
public final class RewardReserveUI extends BaseUI {
    private List<RewardReserve.Entry> entries=List.of();
    private int page;
    private long nextWithdrawal;
    public RewardReserveUI(CantalePlugin plugin,Player player) {
        super(plugin,player,"&8[&6Cantale&8] &7Réserve personnelle",6);
    }
    @Override protected void init(){
        inventory.clear();
        entries=RewardReserve.list(player);
        page=Math.min(page,Math.max(0,(entries.size()-1)/45));
        for(int i=0;i<45 && page*45+i<entries.size();i++){
            var entry=entries.get(page*45+i);
            var icon=entry.item().clone();
            var meta=icon.getItemMeta();
            var lore=new java.util.ArrayList<String>();
            lore.add("§6"+entry.source()+" §7· "+icon.getAmount()+" objet(s)");
            lore.add("§eRetirer ce qui tient en inventaire");
            if(meta.hasLore())lore.addAll(meta.getLore());
            meta.setLore(lore);
            icon.setItemMeta(meta);
            setItem(i,icon);
        }
        if(entries.isEmpty())setItem(22,Material.CHEST,"§7Aucune récompense en attente");
        if(page>0)setItem(46,Material.ARROW,"§ePage précédente");
        if(entries.size()>(page+1)*45)setItem(52,Material.ARROW,"§ePage suivante");
        if(!entries.isEmpty())setItem(48,Material.HOPPER,"§6Tout retirer","§7Le surplus reste ici.");
        addNavigationBar(true,true);
        fillEmpty();
    }
    @Override @EventHandler public void onClick(InventoryClickEvent event){
        if(!event.getView().getTopInventory().equals(inventory))return;
        event.setCancelled(true);
        if(!player.equals(event.getWhoClicked()) || event.getRawSlot()<0 || event.getRawSlot()>=size
                || event.getClick()!=org.bukkit.event.inventory.ClickType.LEFT
                || !player.getItemOnCursor().isEmpty())return;
        super.onClick(event);
    }
    @Override protected void handleClick(int slot){
        if(slot==46 && page>0)page--;
        else if(slot==52 && (page+1)*45<entries.size())page++;
        else if(slot==48 || slot<45 && page*45+slot<entries.size()){
            long now=System.nanoTime();
            if(nextWithdrawal!=0 && now<nextWithdrawal)return;
            nextWithdrawal=now+200_000_000L;
            var ids=slot==48 ? entries.stream().map(RewardReserve.Entry::id).toList() :
                    List.of(entries.get(page*45+slot).id());
            int n=RewardReserve.withdraw(plugin,player,ids);
            player.sendMessage(n==0?"§eAucun objet retirable pour le moment.":"§a"+n+" objet(s) récupéré(s).");
        }
        init();
    }
}
