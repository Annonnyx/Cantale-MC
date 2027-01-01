package fr.cantale.plugin.prestige;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

/** Les points en réserve ne donnent aucun avantage avant le paiement du palier. */
public final class PrestigePromotion {
    public record Requirement(int tier, int cost, int rare, int collectionTier, int categories) {
        public int points() { return PrestigeRules.PLAYER_THRESHOLDS[tier]; }
        public int crowns() { return PrestigeRules.couronnesForPlayerTier(tier); }
    }

    private static final Requirement[] STEPS = {
            new Requirement(1, 5_000, 1, 1, 1),
            new Requirement(2, 15_000, 3, 1, 2),
            new Requirement(3, 40_000, 6, 2, 3),
            new Requirement(4, 90_000, 12, 2, 4),
            new Requirement(5, 175_000, 20, 3, 5),
            new Requirement(6, 350_000, 32, 4, 6)
    };

    private PrestigePromotion() {}

    public record Status(int tier, int total, int rare, long balance) {
        public Requirement next() { return tier < STEPS.length ? STEPS[tier] : null; }
        public boolean ready(int categories) {
            var next = next();
            return next != null && balance >= next.cost() && total >= next.points()
                    && rare >= next.rare() && categories >= next.categories();
        }
    }

    public static Status status(Connection db, UUID player) throws SQLException {
        try (var stmt = db.prepareStatement("""
                SELECT p.balance, COALESCE(pp.points,0), COALESCE(pp.pending_points,0),
                  (SELECT COUNT(*) FROM quest_progress WHERE owner_id=p.uuid AND completed=1 AND outcome='RARE')
                FROM players p LEFT JOIN player_prestige pp ON pp.uuid=p.uuid WHERE p.uuid=?
                """)) {
            stmt.setString(1, player.toString());
            try (var row = stmt.executeQuery()) {
                if (!row.next()) throw new SQLException("Profil introuvable");
                int points = row.getInt(2);
                return new Status(PrestigeRules.playerTier(points), Math.addExact(points, row.getInt(3)),
                        row.getInt(4), row.getLong(1));
            }
        }
    }

    private static void writePoints(Connection db, UUID player, int previous, int total, int tier) throws SQLException {
        int visible = tier == STEPS.length ? total : Math.min(total, STEPS[tier].points() - 1);
        try (var update = db.prepareStatement("""
                UPDATE player_prestige SET points=?, pending_points=?
                WHERE uuid=? AND points+pending_points=?
                """)) {
            update.setInt(1, visible);
            update.setInt(2, total - visible);
            update.setString(3, player.toString());
            update.setInt(4, previous);
            if (update.executeUpdate() != 1) throw new SQLException("Progression modifiée pendant la validation");
        }
    }

    public static void earn(Connection db, boolean sqlite, UUID uuid, int amount) throws SQLException {
        if (amount <= 0) return;
        db.setAutoCommit(false);
        try {
            String prefix = sqlite ? "INSERT OR IGNORE" : "INSERT IGNORE";
            try (var insert = db.prepareStatement(prefix + " INTO player_prestige(uuid,points) VALUES (?,0)")) {
                insert.setString(1, uuid.toString());
                insert.executeUpdate();
            }
            try (var read = db.prepareStatement("SELECT points,pending_points FROM player_prestige WHERE uuid=?"
                    + (sqlite ? "" : " FOR UPDATE"))) {
                read.setString(1, uuid.toString());
                try (var row = read.executeQuery()) {
                    if (!row.next()) throw new SQLException("Prestige introuvable");
                    int points = row.getInt(1);
                    int total = Math.addExact(points, row.getInt(2));
                    writePoints(db, uuid, total, Math.addExact(total, amount), PrestigeRules.playerTier(points));
                }
            }
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw e;
        } finally {
            db.setAutoCommit(true);
        }
    }

    // Le numéro proposé dans le menu empêche un double clic d’acheter le palier suivant.
    public static boolean purchase(Connection db, UUID uuid, int expectedTier, int categories) throws SQLException {
        db.setAutoCommit(false);
        try {
            Status current = status(db, uuid);
            Requirement step = current.next();
            if (step == null || step.tier() != expectedTier || !current.ready(categories)) {
                db.rollback();
                return false;
            }
            try (var pay = db.prepareStatement("""
                    UPDATE players SET balance=balance-?, couronnes=COALESCE(couronnes,0)+?,
                      prestige_crown_tier=? WHERE uuid=? AND balance>=? AND COALESCE(prestige_crown_tier,0)<?
                    """)) {
                pay.setInt(1, step.cost());
                pay.setInt(2, step.crowns());
                pay.setInt(3, expectedTier);
                pay.setString(4, uuid.toString());
                pay.setInt(5, step.cost());
                pay.setInt(6, expectedTier);
                if (pay.executeUpdate() != 1) {
                    db.rollback();
                    return false;
                }
            }
            writePoints(db, uuid, current.total(), current.total(), step.tier());
            db.commit();
            return true;
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw e;
        } finally {
            db.setAutoCommit(true);
        }
    }
}
