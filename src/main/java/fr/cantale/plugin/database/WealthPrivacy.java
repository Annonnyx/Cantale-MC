package fr.cantale.plugin.database;

import fr.cantale.plugin.CantalePlugin;
import java.sql.*;
import java.util.UUID;

/** Un seul consentement pour le profil public et les classements individuels. */
public final class WealthPrivacy {
    private WealthPrivacy() {}
    public static final String SCHEMA="CREATE TABLE IF NOT EXISTS cantale_public_wealth (uuid VARCHAR(36) PRIMARY KEY)";
    public static final String PUBLIC_PLAYERS="(SELECT * FROM players WHERE uuid IN (SELECT uuid FROM cantale_public_wealth)) opted_in";
    public static final String MASKED="CASE WHEN uuid IN (SELECT uuid FROM cantale_public_wealth) THEN balance ELSE NULL END AS balance";

    public static boolean visible(CantalePlugin plugin,UUID owner){
        try(var c=plugin.getDatabaseManager().getConnection()){
            if(c==null)return false;
            try(var st=c.prepareStatement("SELECT 1 FROM cantale_public_wealth WHERE uuid=?")){
                st.setString(1,owner.toString());
                try(var rs=st.executeQuery()){return rs.next();}
            }
        } catch(SQLException ex){
            plugin.getLogger().warning("Confidentialité indisponible · fortune masquée");
            return false;
        }
    }

    public static boolean change(CantalePlugin plugin,UUID owner,boolean publish){
        try(var c=plugin.getDatabaseManager().getConnection()){
            if(c==null)return false;
            var sql=publish?(plugin.getDatabaseManager().isSQLite()?"INSERT OR IGNORE":"INSERT IGNORE")
                    +" INTO cantale_public_wealth (uuid) VALUES (?)":"DELETE FROM cantale_public_wealth WHERE uuid=?";
            try(var st=c.prepareStatement(sql)){
                st.setString(1,owner.toString());
                st.executeUpdate();
                return true;
            }
        } catch(SQLException ex){
            plugin.getLogger().warning("Réglage de confidentialité non enregistré · "+ex.getMessage());
            return false;
        }
    }
}
