package fr.cantale.plugin.prestige;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

/** Le prestige visible reste compatible avec les quotas et les classements existants. */
public final class KingdomPromotion {
    public record Step(int tier, int cost, int claims, int longWins) {
        public int points() { return PrestigeRules.KINGDOM_THRESHOLDS[tier]; }
    }
    private static final Step[] STEPS = {
            new Step(1, 25_000, 2, 0), new Step(2, 75_000, 4, 1),
            new Step(3, 175_000, 8, 2), new Step(4, 350_000, 12, 4), new Step(5, 750_000, 16, 8)
    };
    public record State(int id, UUID leader, int points, int total, double bank, int claims, int longWins) {
        public int tier() { return PrestigeRules.kingdomTier(points); }
        public Step next() { return tier() == STEPS.length ? null : STEPS[tier()]; }
        public boolean ready() {
            Step s = next();
            return s != null && bank >= s.cost() && total >= s.points()
                    && claims >= s.claims() && longWins >= s.longWins();
        }
    }

    private KingdomPromotion() {}

    public static State read(Connection db, int id) throws SQLException {
        try (var stmt = db.prepareStatement("""
                SELECT f.leader_uuid, COALESCE(f.prestige,0), f.prestige_pending, f.balance,
                  (SELECT COUNT(*) FROM claims c WHERE c.faction_id=f.id),
                  (SELECT COUNT(*) FROM quest_winners q WHERE q.faction_id=f.id
                    AND (q.instance_id LIKE 'FACTION:WEEKLY:%' OR q.instance_id LIKE 'FACTION:MONTHLY:%'
                         OR q.instance_id LIKE 'FACTION:SEASONAL:%'))
                FROM factions f WHERE f.id=?
                """)) {
            stmt.setInt(1, id);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next()) throw new SQLException("Royaume introuvable");
                int points = rs.getInt(2);
                return new State(id, UUID.fromString(rs.getString(1)), points, Math.addExact(points, rs.getInt(3)),
                        rs.getDouble(4), rs.getInt(5), rs.getInt(6));
            }
        }
    }

    private static int visible(int tier, int total) {
        return tier == STEPS.length ? total : Math.min(total, STEPS[tier].points() - 1);
    }

    public static int earn(Connection db, int id, int amount) throws SQLException {
        if (amount <= 0) throw new IllegalArgumentException("Points invalides");
        try (var get = db.prepareStatement("SELECT COALESCE(prestige,0),prestige_pending FROM factions WHERE id=?");
             var put = db.prepareStatement("""
                UPDATE factions SET prestige=?,prestige_pending=?
                WHERE id=? AND COALESCE(prestige,0)=? AND prestige_pending=?
                """)) {
            get.setInt(1, id);
            for (int i = 0; i < 3; i++) {
                int points, pending;
                try (var rs = get.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Royaume absent");
                    points = rs.getInt(1);
                    pending = rs.getInt(2);
                }
                int total = Math.addExact(Math.addExact(points, pending), amount);
                int unlocked = visible(PrestigeRules.kingdomTier(points), total);
                put.setInt(1, unlocked);
                put.setInt(2, total - unlocked);
                put.setInt(3, id);
                put.setInt(4, points);
                put.setInt(5, pending);
                if (put.executeUpdate() == 1) return unlocked;
            }
            throw new SQLException("Prestige modifié en parallèle");
        }
    }

    public static State purchase(Connection db, int id, UUID actor, String name, int expectedTier) throws SQLException {
        db.setAutoCommit(false);
        try {
            var state = read(db, id);
            var step = state.next();
            if (!state.leader().equals(actor) || !state.ready() || step.tier() != expectedTier) {
                db.rollback();
                return null;
            }
            int points = visible(expectedTier, state.total());
            try (var pay = db.prepareStatement("""
                    UPDATE factions SET balance=balance-?,prestige=?,prestige_pending=?
                    WHERE id=? AND leader_uuid=? AND balance>=? AND COALESCE(prestige,0)=? AND prestige_pending=?
                      AND (SELECT COUNT(*) FROM claims WHERE faction_id=?)>=?
                    """)) {
                pay.setInt(1, step.cost());
                pay.setInt(2, points);
                pay.setInt(3, state.total() - points);
                pay.setInt(4, id);
                pay.setString(5, actor.toString());
                pay.setInt(6, step.cost());
                pay.setInt(7, state.points());
                pay.setInt(8, state.total() - state.points());
                pay.setInt(9, id);
                pay.setInt(10, step.claims());
                if (pay.executeUpdate() != 1) {
                    db.rollback();
                    return null;
                }
            }
            var result = read(db, id);
            try (var log = db.prepareStatement("""
                    INSERT INTO faction_bank_log(faction_id,player_uuid,player_name,action,amount,balance_after,reason,created_at)
                    VALUES (?,?,?,'PRESTIGE',?,?,?,?)
                    """)) {
                log.setInt(1, id);
                log.setString(2, actor.toString());
                log.setString(3, name);
                log.setInt(4, step.cost());
                log.setDouble(5, result.bank());
                log.setString(6, "Passage R" + expectedTier);
                log.setLong(7, System.currentTimeMillis() / 1000L);
                log.executeUpdate();
            }
            db.commit();
            return result;
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw e;
        } finally { db.setAutoCommit(true); }
    }
}
