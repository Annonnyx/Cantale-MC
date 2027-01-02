package fr.cantale.plugin.database;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Material;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Persistance des plafonds quotidiens d'achat/vente du shop admin
 * (un compteur par joueur et par Material, remis à zéro chaque jour).
 */
public class ShopDAO {

    private final CantalePlugin plugin;

    public ShopDAO(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    /** Quantité déjà vendue aujourd'hui par ce joueur pour ce Material (0 si aucune ou jour différent). */
    public int getSoldToday(UUID uuid, Material material) {
        return getUsage(uuid, material)[0];
    }

    /** Quantité déjà achetée aujourd'hui par ce joueur pour ce Material (0 si aucune ou jour différent). */
    public int getBoughtToday(UUID uuid, Material material) {
        return getUsage(uuid, material)[1];
    }

    private static String today() {
        return LocalDate.now(java.time.ZoneId.of("Europe/Paris")).toString();
    }

    private int[] getUsage(UUID uuid, Material material) {
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            return read(conn,uuid,material,today());
        } catch (SQLException ex) {
            plugin.getLogger().warning("[Shop] Plafonds indisponibles "+ex.getMessage());
            // Une lecture en erreur ne remet pas les plafonds à zéro.
            return new int[]{Integer.MAX_VALUE,Integer.MAX_VALUE};
        }
    }

    public int getSoldValueToday(UUID uuid) {
        return getSoldToday(uuid, Material.AIR);
    }

    private static int[] read(Connection conn,UUID id,Material material,String date) throws SQLException {
        if(conn==null)throw new SQLException("Connexion indisponible");
        try (var ps=conn.prepareStatement("""
                SELECT sold_qty,bought_qty FROM shop_daily_limits
                WHERE player_uuid=? AND material=? AND limit_date=?
                """)){
            ps.setString(1,id.toString());
            ps.setString(2,material.name());
            ps.setString(3,date);
            try(var rs=ps.executeQuery()){
                return rs.next()?new int[]{rs.getInt(1),rs.getInt(2)}:new int[2];
            }
        }
    }

    /** Le débit ou crédit verrouille le portefeuille avant la relecture des deux plafonds. */
    public boolean trade(UUID id,Material material,int qty,double delta,int itemCap,int valueCap) {
        if(!Double.isFinite(delta) || delta==0 || qty<=0 || material.isAir())return false;
        String date=today();
        try(var c=plugin.getDatabaseManager().getConnection()){
            return SqlTransaction.execute(c,()->{
                if(!PlayerBalanceRepository.applyDelta(c,id,delta))return false;
                int[] usage=read(c,id,material,date);
                boolean sale=delta>0;
                int column=sale?0:1;
                if(itemCap>0 && qty>itemCap-usage[column])throw new SQLException("Limite atteinte");
                usage[column]=Math.addExact(usage[column],qty);
                store(c,id,material,date,usage);
                if(sale){
                    int[] value=read(c,id,Material.AIR,date);
                    if(delta>valueCap-value[0])throw new SQLException("Plafond atteint");
                    value[0]+=Math.toIntExact(Math.round(delta));
                    store(c,id,Material.AIR,date,value);
                }
                return true;
            });
        }catch(SQLException | ArithmeticException ex){
            plugin.getLogger().warning("[Shop] Transaction non validée "+ex.getMessage());
            return false;
        }
    }

    private void store(Connection conn,UUID id,Material material,String date,int[] usage)throws SQLException{
        String sql=plugin.getDatabaseManager().upsertSql(
                "shop_daily_limits (player_uuid, material, limit_date, sold_qty, bought_qty)",
                "?, ?, ?, ?, ?","limit_date=VALUES(limit_date),sold_qty=VALUES(sold_qty),bought_qty=VALUES(bought_qty)");
        try(var ps=conn.prepareStatement(sql)){
            ps.setString(1,id.toString());
            ps.setString(2,material.name());
            ps.setString(3,date);
            ps.setInt(4,usage[0]);
            ps.setInt(5,usage[1]);
            ps.executeUpdate();
        }
    }
}
