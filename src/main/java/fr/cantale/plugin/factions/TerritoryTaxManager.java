package fr.cantale.plugin.factions;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.database.TerritoryLedger;
import fr.cantale.plugin.skills.Skill;
import java.sql.SQLException;

public final class TerritoryTaxManager {
    private final CantalePlugin plugin;
    public TerritoryTaxManager(CantalePlugin plugin) { this.plugin=plugin; }

    public void collectTaxes() {
        long now=java.time.Instant.now().getEpochSecond();
        var db=plugin.getDatabaseManager();
        var factions=plugin.getFactionManager();
        java.util.Set<Integer> due=new java.util.HashSet<>();
        try(var c=db.getConnection()){
            if(c==null)return;
            try(var ps=c.prepareStatement("""
                SELECT f.id FROM factions f LEFT JOIN territory_dues d ON d.faction_id=f.id
                WHERE d.next_due IS NULL OR d.next_due<=?
                """)){
                ps.setLong(1,now);
                try(var rs=ps.executeQuery()){while(rs.next())due.add(rs.getInt(1));}
            }
        }catch(SQLException ex){
            plugin.getLogger().warning("Échéances indisponibles "+ex.getMessage());
            return;
        }
        for(int id:due){
            Faction faction=factions.getFaction(id);
            if(faction==null || plugin.getSkillService()==null)continue;
            int merchants=plugin.getSkillService().count(faction,Skill.NEGOCIANT);
            TerritoryLedger.Result result;
            try(var conn=db.getConnection()){
                result=TerritoryLedger.settle(conn,id,now,merchants,db.isSQLite());
            }catch(SQLException ex){
                plugin.getLogger().warning("Échéance non confirmée pour "+id+" · "+ex.getMessage());
                continue;
            }
            if(result==null)continue;
            faction.setBalance(result.balance());
            result.removed().forEach(factions::claimRemoved);
            if(result.tax()==0)continue;
            String message=result.state().suspended() ? removalNotice(result.removed().size())+
                    " Aucun débit. Expansion bloquée jusqu’à une échéance payée ou exonérée."
                    : result.state().overdue() ? "Taxe impayée. Alimentez la banque sous 24 h."
                    : "Taxe de territoire payée.";
            plugin.getLogger().info("[Taxe] "+faction.getName()+" · "+message);
            for(var member:faction.getMembers()){
                var player=plugin.getServer().getPlayer(member);
                if(player==null) continue;
                String detail=faction.isLeader(member) ? " Montant évalué · "+result.tax()+" Cantox." : "";
                player.sendMessage("§6[Taxe] §f"+message+detail);
            }
        }
    }
    static String removalNotice(int count) {
        return count < 0 ? "Échec du retrait de territoire, vérifie les claims."
                : count == 0 ? "Aucun claim retiré." : count + (count == 1 ? " claim retiré." : " claims retirés.");
    }
}
