package fr.cantale.plugin.crate;

import fr.cantale.plugin.CantalePlugin;
import java.sql.*;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import static org.bukkit.persistence.PersistentDataType.*;

/**
 * Les surplus et l'inventaire sont enregistrés dans le même fichier joueur.
 * Aucune case de stockage n'est exposée à un client. Les vues ne reçoivent que des copies.
 */
public final class RewardReserve implements Listener {
    private static final NamespacedKey ROOT = key("rewards_v1"), ITEM = key("item"), SOURCE = key("source");
    private static final NamespacedKey RECEIPT = key("delivery_receipt");
    private final CantalePlugin plugin;
    public RewardReserve(CantalePlugin plugin) { this.plugin = plugin; }
    public record Entry(NamespacedKey id, String source, ItemStack item) {}
    private static NamespacedKey key(String part) { return new NamespacedKey("cantale",part); }
    private static PersistentDataContainer store(Player p) {
        var data=p.getPersistentDataContainer();
        return data.getOrDefault(ROOT,TAG_CONTAINER,data.getAdapterContext().newPersistentDataContainer());
    }
    public static int count(Player p) { return store(p).getKeys().size(); }
    private static Entry decode(PersistentDataContainer root, NamespacedKey id) {
        var row=root.get(id,TAG_CONTAINER);
        if (row==null) return null;
        return new Entry(id,row.getOrDefault(SOURCE,STRING,"Cantale"),
                ItemStack.deserializeBytes(Objects.requireNonNull(row.get(ITEM,BYTE_ARRAY))));
    }
    public static List<Entry> list(Player p) {
        var root=store(p);
        return root.getKeys().stream().sorted(Comparator.comparing(NamespacedKey::getKey))
                .map(k->decode(root,k)).filter(Objects::nonNull).toList();
    }
    private static void write(PersistentDataContainer root, Entry e) {
        var row=root.getAdapterContext().newPersistentDataContainer();
        row.set(ITEM,BYTE_ARRAY,e.item.serializeAsBytes());
        row.set(SOURCE,STRING,e.source);
        root.set(e.id,TAG_CONTAINER,row);
    }
    private static void save(Player p,PersistentDataContainer root) {
        if (root.getKeys().isEmpty()) p.getPersistentDataContainer().remove(ROOT);
        else p.getPersistentDataContainer().set(ROOT,TAG_CONTAINER,root);
    }

    // Le seul chemin d'entrée est un gain construit par le plugin.
    public static void give(CantalePlugin plugin,Player p,String source,Collection<ItemStack> gains) {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Remise hors du thread du jeu");
        if(!p.isOnline()){
            for(var item:gains) if(item!=null && !item.isEmpty()) queue(plugin,p.getUniqueId(),source,item);
            return;
        }
        List<ItemStack> left=new ArrayList<>();
        boolean inGame=plugin.getMinigameManager()!=null && plugin.getMinigameManager().isInEvent(p.getUniqueId());
        for (var item:gains) {
            if(item==null || item.isEmpty()) continue;
            if(inGame) left.add(item.clone());
            else left.addAll(p.getInventory().addItem(item.clone()).values());
        }
        if(left.isEmpty()) return;
        if(!inGame && plugin.getPrivateChestService()!=null)
            left=plugin.getPrivateChestService().storeItemsInPrivateChest(p.getUniqueId(),left);
        if(left.isEmpty()) return;
        var root=store(p);
        for(var item:left) write(root,new Entry(key("g"+System.currentTimeMillis()+"_"+UUID.randomUUID()),source,item));
        save(p,root);
        String msg="Réserve · "+left.size()+" gain(s) en attente · /cantale reserve";
        if(plugin.getClientMapBridge()==null || !plugin.getClientMapBridge().notice(p,msg,false)) p.sendMessage("§6"+msg);
    }
    public static int withdraw(CantalePlugin plugin,Player p,Collection<NamespacedKey> ids) {
        if(!Bukkit.isPrimaryThread() || !p.isOnline() || plugin.getMinigameManager()!=null
                && plugin.getMinigameManager().isInEvent(p.getUniqueId())) return 0;
        var root=store(p);
        int delivered=0;
        for(var id:new LinkedHashSet<>(ids)){
            Entry e=decode(root,id);
            if(e==null) continue;
            var leftovers=p.getInventory().addItem(e.item.clone());
            int remaining=leftovers.values().stream().mapToInt(ItemStack::getAmount).sum();
            if(remaining==e.item.getAmount()) continue;
            delivered+=e.item.getAmount()-remaining;
            if(remaining==0) root.remove(id);
            else { e.item.setAmount(remaining);write(root,e); }
        }
        if(delivered>0)save(p,root);
        return delivered;
    }

    /** Les récompenses hors ligne ont un identifiant unique. Un reçu survit à la perte de l'accusé SQL. */
    public static void queue(CantalePlugin plugin,UUID owner,String source,ItemStack item) {
        try(var c=plugin.getDatabaseManager().getConnection()){
            if(c==null)throw new SQLException("Connexion indisponible");
            try(var ps=c.prepareStatement("INSERT INTO cantale_deliveries (token,owner,origin,stack) VALUES (?,?,?,?)")){
                ps.setString(1,UUID.randomUUID().toString());
                ps.setString(2,owner.toString());
                ps.setString(3,source);
                ps.setBytes(4,item.serializeAsBytes());
                ps.executeUpdate();
            }
        } catch(SQLException ex){throw new IllegalStateException("Remise en attente pour "+owner,ex);}
    }
    @EventHandler public void join(PlayerJoinEvent event) {
        Player p=event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin,()->{if(p.isOnline()) deliverPending(p);},40);
    }
    private record Pending(String token,String source,byte[] item){}
    private void acknowledge(Player p) throws SQLException {
        var data=p.getPersistentDataContainer();
        if(!data.has(RECEIPT,STRING))return;
        try(var c=plugin.getDatabaseManager().getConnection()){
            if(c==null)throw new SQLException("Connexion indisponible");
            try(var ack=c.prepareStatement("UPDATE cantale_deliveries SET delivered=1 WHERE owner=? AND token=?")){
                ack.setString(1,p.getUniqueId().toString());
                ack.setString(2,data.get(RECEIPT,STRING));
                ack.executeUpdate();
            }
        }
        data.remove(RECEIPT);
    }

    public void deliverPending(Player p){
        if(!p.isOnline() || !Bukkit.isPrimaryThread())return;
        try {
            acknowledge(p);
            List<Pending> rows=new ArrayList<>();
            // Libère la connexion unique de SQLite avant d'accéder aux coffres privés.
            try(var c=plugin.getDatabaseManager().getConnection()){
                if(c==null)return;
                try(var read=c.prepareStatement("SELECT token,origin,stack FROM cantale_deliveries WHERE owner=? AND delivered=0 LIMIT 16")){
                    read.setString(1,p.getUniqueId().toString());
                    try(var rs=read.executeQuery()){
                        while(rs.next())rows.add(new Pending(rs.getString(1),rs.getString(2),rs.getBytes(3)));
                    }
                }
            }
            for(var row:rows){
                give(plugin,p,row.source(),List.of(ItemStack.deserializeBytes(row.item())));
                p.getPersistentDataContainer().set(RECEIPT,STRING,row.token());
                p.saveData();
                acknowledge(p);
            }
            if(rows.size()==16)Bukkit.getScheduler().runTaskLater(plugin,()->deliverPending(p),20);
        } catch(SQLException ex){
            plugin.getLogger().warning("Remise différée pour "+p.getUniqueId()+" "+ex.getMessage());
        }
    }
}
