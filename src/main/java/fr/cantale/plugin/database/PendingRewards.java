package fr.cantale.plugin.database;

import fr.cantale.plugin.rank.PlayerRank;
import java.sql.*;
import java.util.UUID;
import static fr.cantale.plugin.discord.BotStore.update;

public final class PendingRewards {
    private PendingRewards() {}
    public record Prize(long id, String type, String value, int quantity) {}

    /** 0 disponible, 1 livré, 2 remise en jeu réservée. Ne jamais rejouer une remise incertaine. */
    public static Prize take(Connection db, boolean sqlite, UUID uuid, long id) throws SQLException {
        return SqlTransaction.execute(db, () -> {
            if (update(db,"UPDATE pending_rewards SET claimed=2 WHERE player_uuid=? AND id=? AND claimed=0",
                    uuid.toString(),id)!=1) return null;
            Prize prize;
            try (var s=db.prepareStatement("SELECT reward_type,reward_value,quantity FROM pending_rewards WHERE id=?")) {
                s.setLong(1,id);
                try (var rs=s.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Lot absent");
                    prize=new Prize(id,rs.getString(1),rs.getString(2),rs.getInt(3));
                }
            }
            switch (prize.type()) {
                case "CANTOX" -> {
                    double amount=Double.parseDouble(prize.value());
                    if (amount<=0 || !PlayerBalanceRepository.applyDelta(db,uuid,amount)) throw new SQLException("Crédit impossible");
                }
                case "RANK" -> {
                    var rank=PlayerRank.fromString(prize.value());
                    if (rank == PlayerRank.NONE || rank.isStaff()) throw new SQLException("Grade invalide");
                    try (var s=db.prepareStatement("SELECT role FROM player_permissions WHERE uuid=?"+(sqlite?"":" FOR UPDATE"))) {
                        s.setString(1,uuid.toString());
                        try (var rs=s.executeQuery()) {
                            if (rs.next() && PlayerRank.fromString(rs.getString(1)).ordinal()>rank.ordinal())
                                throw new SQLException("Grade actuel supérieur");
                        }
                    }
                    PlayerPermissionRepository.setRole(db,sqlite,uuid,rank.name());
                }
                default -> { return prize; }
            }
            if (!finish(db,id,true)) throw new SQLException("Reçu absent");
            return prize;
        });
    }

    public static boolean finish(Connection db,long id,boolean delivered) throws SQLException {
        return update(db,"UPDATE pending_rewards SET claimed=? WHERE id=? AND claimed=2",delivered?1:0,id)==1;
    }
}
