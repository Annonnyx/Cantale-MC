package fr.cantale.plugin.database;

import fr.cantale.plugin.factions.Claim;
import fr.cantale.plugin.skills.SkillFormulas;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Le verrou du royaume sérialise encaissements, sanctions et nouvelles extensions. */
public final class TerritoryLedger {
    public static final String SCHEMA = """
        CREATE TABLE IF NOT EXISTS territory_dues (
            faction_id INTEGER PRIMARY KEY,
            next_due BIGINT NOT NULL,
            overdue INTEGER NOT NULL,
            suspended INTEGER NOT NULL,
            FOREIGN KEY (faction_id) REFERENCES factions(id) ON DELETE CASCADE
        )
        """;
    public static final long DAY = 86400;
    public static final int FLOOR = 15, MAX_LOSS = 5;
    public record State(long due, boolean overdue, boolean suspended) {}
    public record Result(double balance, double tax, State state, List<Claim> removed) {}
    private TerritoryLedger() {}

    public static double tax(int size,int merchants) {
        return size <= FLOOR ? 0 : Math.round(SkillFormulas.discountedAmount(5d*size,merchants)*100)/100d;
    }

    private static double lock(Connection c,int id,boolean sqlite) throws SQLException {
        if(c.getAutoCommit())throw new SQLException("Transaction requise");
        try(var ps=c.prepareStatement("SELECT balance FROM factions WHERE id=?"+(sqlite?"":" FOR UPDATE"))){
            ps.setInt(1,id);
            try(var rs=ps.executeQuery()){
                if(!rs.next())throw new SQLException("Royaume introuvable");
                double balance=rs.getDouble(1);
                if(rs.wasNull() || !Double.isFinite(balance) || balance<0)throw new SQLException("Solde illisible");
                return balance;
            }
        }
    }

    public static State state(Connection c,int id) throws SQLException {
        if(c==null)throw new SQLException("Base indisponible");
        try(var ps=c.prepareStatement("SELECT next_due,overdue,suspended FROM territory_dues WHERE faction_id=?")){
            ps.setInt(1,id);
            try(var rs=ps.executeQuery()){
                return rs.next()?new State(rs.getLong(1),rs.getBoolean(2),rs.getBoolean(3)):null;
            }
        }
    }

    public static boolean canAdd(Connection c,int id,boolean sqlite) throws SQLException {
        lock(c,id,sqlite);
        State s=state(c,id);
        return s==null || !s.suspended();
    }

    public static Result settle(Connection c,int id,long now,int merchants,boolean sqlite) throws SQLException {
        return SqlTransaction.execute(c,()->{
            double balance=lock(c,id,sqlite);
            State previous=state(c,id);
            if(previous!=null && previous.due()>now)return null;
            int total=0;
            List<Claim> candidates=new ArrayList<>();
            // Les anciens claims sans date sont départagés par l'identifiant d'insertion.
            String sql="""
                SELECT c.id,c.world,c.chunk_x,c.chunk_z,c.created_at,c.pasdic,h.world AS protected_world
                FROM claims c LEFT JOIN heritage_chunks h
                    ON h.world=c.world AND h.chunk_x=c.chunk_x AND h.chunk_z=c.chunk_z
                WHERE c.faction_id=?
                ORDER BY c.pasdic ASC,c.created_at DESC,c.id DESC
                """;
            try(var ps=c.prepareStatement(sql+(sqlite?"":" FOR UPDATE"))){
                ps.setInt(1,id);
                try(var rs=ps.executeQuery()){
                    while(rs.next()){
                        total++;
                        if(candidates.size()<MAX_LOSS && rs.getString(7)==null)
                            candidates.add(new Claim(rs.getInt(1),id,rs.getString(2),rs.getInt(3),
                                    rs.getInt(4),rs.getLong(5),rs.getBoolean(6)));
                    }
                }
            }
            double amount=tax(total,merchants);
            boolean late=balance<amount;
            List<Claim> removed=new ArrayList<>();
            if(!late && amount>0){
                if(!FactionBalanceRepository.applyDelta(c,id,-amount))throw new SQLException("Débit refusé");
                balance=FactionBalanceRepository.readBalance(c,id);
            }else if(late && previous!=null && previous.overdue()){
                try(var remove=c.prepareStatement("DELETE FROM claims WHERE id=? AND faction_id=?")){
                    for(Claim claim:candidates){
                        if(total<=FLOOR || tax(total,merchants)<=balance)break;
                        remove.setInt(1,claim.getId());
                        remove.setInt(2,id);
                        if(remove.executeUpdate()!=1)throw new SQLException("Territoire modifié");
                        removed.add(claim);
                        total--;
                    }
                }
            }
            State next=new State(now+DAY,late,late && (!removed.isEmpty() || previous!=null && previous.suspended()));
            try(var ps=c.prepareStatement(previous==null
                    ?"INSERT INTO territory_dues (next_due,overdue,suspended,faction_id) VALUES (?,?,?,?)"
                    :"UPDATE territory_dues SET next_due=?,overdue=?,suspended=? WHERE faction_id=?")){
                ps.setLong(1,next.due());
                ps.setBoolean(2,next.overdue());
                ps.setBoolean(3,next.suspended());
                ps.setInt(4,id);
                if(ps.executeUpdate()!=1)throw new SQLException("Échéance non enregistrée");
            }
            return new Result(balance,amount,next,List.copyOf(removed));
        });
    }
}
