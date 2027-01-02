package fr.cantale.plugin.boutique;

import fr.cantale.plugin.database.SqlTransaction;
import fr.cantale.plugin.rank.PlayerRank;
import fr.cantale.plugin.rank.SubscriptionRules;
import java.sql.*;
import java.util.UUID;

/** Une transaction par lancer. Une ancienne clé passe par la file de livraison matérielle. */
public final class RouletteDelivery {
    private RouletteDelivery() {}

    public static boolean settle(Connection c, boolean sqlite, UUID id, int spin,
                                 RouletteRules.Prize prize, byte[] legacyKey, long now) throws SQLException {
        String owner=id.toString();
        return SqlTransaction.execute(c,()->{
            if(write(c,"UPDATE shop_roulette_spins SET delivered=1 WHERE id=? AND player_uuid=? AND prize_id=? AND delivered=0",
                    spin,owner,prize.id())!=1)return false;
            long until;
            PlayerRank rank;
            try(var ps=c.prepareStatement("SELECT roulette_rank,roulette_until FROM players WHERE uuid=?"+(sqlite?"":" FOR UPDATE"))){
                ps.setString(1,owner);
                try(var rs=ps.executeQuery()){
                    if(!rs.next())throw new SQLException("Compte de jeu introuvable");
                    until=rs.getLong(2);
                    rank=until>now?PlayerRank.fromString(rs.getString(1)):PlayerRank.NONE;
                }
            }
            String insert=sqlite?"INSERT OR IGNORE":"INSERT IGNORE";
            switch(prize.kind()){
                case "couronnes" -> credit(c,owner,prize.amount());
                case "rank" -> {
                    var earned=prize.id().startsWith("vip")?PlayerRank.VIP:PlayerRank.AVENTURIER;
                    write(c,"UPDATE players SET roulette_rank=?,roulette_until=? WHERE uuid=?",
                            SubscriptionRules.higher(rank,earned).name(),Math.max(now,until)+86400L*prize.amount(),owner);
                }
                case "tag" -> {
                    boolean ember=prize.id().equals("tag_braise");
                    String tag=ember?"tag-braise":"titre-recrue";
                    write(c,insert+" INTO custom_tags(tag_id,display_name) VALUES(?,?)",tag,ember?"Braise":"Recrue");
                    if(write(c,insert+" INTO player_unlocked_tags(uuid,tag_id) VALUES(?,?)",owner,tag)==0)
                        credit(c,owner,10);
                }
                case "cosmetic" -> {
                    boolean cape=prize.id().equals("mythic_cosmetic");
                    if(write(c,insert+" INTO player_cosmetics(uuid,cosmetic_id,kind,equipped,unlocked_at) VALUES(?,?,?,0,?)",
                            owner,cape?"cape_royal":"aura_ember",cape?"CAPE":"AURA",now)==0)credit(c,owner,25);
                }
                case "vote_key" -> {
                    if(legacyKey==null || legacyKey.length==0)throw new SQLException("Clé indisponible");
                    write(c,"INSERT INTO cantale_deliveries(token,owner,origin,stack) VALUES(?,?,?,?)",
                            UUID.randomUUID().toString(),owner,"Roulette",legacyKey);
                }
                default -> throw new SQLException("Lot inconnu");
            }
            return true;
        });
    }

    private static void credit(Connection c,String owner,int amount)throws SQLException {
        if(write(c,"UPDATE players SET couronnes=couronnes+? WHERE uuid=?",amount,owner)!=1)
            throw new SQLException("Crédit refusé");
    }

    private static int write(Connection c,String sql,Object... values)throws SQLException {
        try(var ps=c.prepareStatement(sql)){
            for(int i=0;i<values.length;i++)ps.setObject(i+1,values[i]);
            return ps.executeUpdate();
        }
    }
}
