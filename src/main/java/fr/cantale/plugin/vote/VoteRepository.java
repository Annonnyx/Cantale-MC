package fr.cantale.plugin.vote;

import java.sql.*;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.time.YearMonth;
import fr.cantale.plugin.util.PublicRankingExclusions;

/** Un vote, sa récompense en attente et les compteurs partagent une seule transaction. */
final class VoteRepository {
    record Request(UUID player, String name, String service, String site, String address,
                   String externalId, String reward, int cooldownHours, int partyGoal, long now) {}
    record Receipt(long id, int total, int streak, boolean party) {}

    private VoteRepository() {}

    static Receipt record(Connection db, boolean sqlite, Request vote) throws SQLException {
        if (db == null || !db.getAutoCommit()) throw new SQLException("Connexion de vote indisponible");
        db.setAutoCommit(false);
        try {
            Receipt result = accept(db, sqlite, vote);
            db.commit();
            return result;
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw e;
        } finally {
            db.setAutoCommit(true);
        }
    }

    private static Receipt accept(Connection db, boolean sqlite, Request v) throws SQLException {
        String uuid = v.player().toString();
        if (v.externalId() != null) {
            String insert = sqlite ? "INSERT OR IGNORE" : "INSERT IGNORE";
            if (update(db, insert + " INTO vote_external_ids (site,external_id,player_name,claimed_at) VALUES (?,?,?,?)",
                    v.service(), v.externalId(), v.name(), v.now()) == 0) return null;
        }

        // L'upsert prend le verrou du joueur avant le contrôle du délai, même au premier vote.
        update(db, "INSERT INTO vote_stats (player_uuid,player_name) VALUES (?,?) " +
                (sqlite ? "ON CONFLICT(player_uuid) DO NOTHING" : "ON DUPLICATE KEY UPDATE player_uuid=player_uuid"),
                uuid, v.name());
        if (v.cooldownHours() > 0) {
            try (PreparedStatement ps = db.prepareStatement(
                    "SELECT 1 FROM votes WHERE player_uuid=? AND site=? AND voted_at>? LIMIT 1")) {
                ps.setString(1, uuid);
                ps.setString(2, v.site());
                ps.setLong(3, v.now() - 3600L * v.cooldownHours());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return null;
                }
            }
        }
        long day = v.now() / 86400;
        var date = Instant.ofEpochSecond(v.now()).atZone(ZoneOffset.UTC);
        int month = date.getYear() * 100 + date.getMonthValue();
        update(db, """
                UPDATE vote_stats SET player_name=?, total_votes=total_votes+1,
                  streak_days=CASE WHEN last_vote_day=? THEN streak_days
                                   WHEN last_vote_day=? THEN streak_days+1 ELSE 1 END,
                  monthly_votes=CASE WHEN last_month=? THEN monthly_votes+1 ELSE 1 END,
                  last_vote_day=?, last_vote_at=?, last_month=? WHERE player_uuid=?
                """, v.name(), day, day-1, month, day, v.now(), month, uuid);

        long id;
        try (PreparedStatement ps = db.prepareStatement("""
                INSERT INTO votes (player_uuid,player_name,site,address,tier,reward_summary,delivered,voted_at)
                VALUES (?,?,?,?,'VOTE',?,0,?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, uuid);
            ps.setString(2, v.name());
            ps.setString(3, v.site());
            ps.setString(4, v.address());
            ps.setString(5, v.reward());
            ps.setLong(6, v.now());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) throw new SQLException("Identifiant du vote absent");
                id = rs.getLong(1);
            }
        }
        boolean party = false;
        if (v.partyGoal() > 0) {
            // La ligne peut aussi manquer après une réinitialisation de saison.
            update(db, "INSERT INTO vote_party (id, day, count, goal) VALUES (1, 0, 0, 50) " +
                    (sqlite ? "ON CONFLICT(id) DO NOTHING" : "ON DUPLICATE KEY UPDATE id=id"));
            // Le verrou sur la ligne globale reste détenu jusqu'au commit.
            update(db, "UPDATE vote_party SET count=CASE WHEN day=? THEN count+1 ELSE 1 END, day=?, goal=? WHERE id=1",
                    day, day, v.partyGoal());
            try (Statement st = db.createStatement(); ResultSet rs = st.executeQuery("SELECT count FROM vote_party WHERE id=1")) {
                if (!rs.next()) throw new SQLException("Compteur VoteParty absent");
                party = rs.getInt(1) == v.partyGoal();
            }
        }
        try (PreparedStatement ps = db.prepareStatement("SELECT total_votes,streak_days FROM vote_stats WHERE player_uuid=?")) {
            ps.setString(1, uuid);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Compteurs de vote absents");
                return new Receipt(id, rs.getInt(1), rs.getInt(2), party);
            }
        }
    }

    static boolean claim(Connection db, long id, UUID player) throws SQLException {
        return db != null && update(db, """
                UPDATE votes SET delivered=1,delivered_at=? WHERE id=? AND player_uuid=? AND delivered=0
                """, Instant.now().getEpochSecond(), id, player.toString()) == 1;
    }

    record Prize(int month, int position) {}

    /** Classement du mois clos depuis les votes horodatés, même après un redémarrage. */
    static void settleMonth(Connection db, boolean sqlite, YearMonth month, int limit) throws SQLException {
        long start = month.atDay(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond();
        long end = month.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond();
        String sql = "SELECT player_uuid FROM votes WHERE voted_at>=? AND voted_at<? "
                + PublicRankingExclusions.andExclude("player_name", "player_uuid")
                + " GROUP BY player_uuid ORDER BY COUNT(*) DESC, MAX(voted_at), player_uuid LIMIT ?";
        List<String> winners = new ArrayList<>();
        try (PreparedStatement ps = db.prepareStatement(sql)) {
            ps.setLong(1, start);
            ps.setLong(2, end);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) winners.add(rs.getString(1));
            }
        }
        String insert = sqlite ? "INSERT OR IGNORE" : "INSERT IGNORE";
        for (int i = 0; i < winners.size(); i++) {
            update(db, insert + " INTO vote_monthly_rewards (month_id,position_id,player_uuid) VALUES (?,?,?)",
                    month.getYear() * 100 + month.getMonthValue(), i + 1, winners.get(i));
        }
    }

    static List<Prize> pendingPrizes(Connection db, UUID player) throws SQLException {
        List<Prize> result = new ArrayList<>();
        try (PreparedStatement ps = db.prepareStatement(
                "SELECT month_id,position_id FROM vote_monthly_rewards WHERE player_uuid=? AND delivered=0")) {
            ps.setString(1, player.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(new Prize(rs.getInt(1), rs.getInt(2)));
            }
        }
        return result;
    }

    static boolean claimPrize(Connection db, UUID player, Prize prize) throws SQLException {
        return update(db, """
                UPDATE vote_monthly_rewards SET delivered=1
                WHERE month_id=? AND position_id=? AND player_uuid=? AND delivered=0
                """, prize.month(), prize.position(), player.toString()) == 1;
    }

    private static int update(Connection db, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement(sql)) {
            for (int i=0; i<args.length; i++) ps.setObject(i+1, args[i]);
            return ps.executeUpdate();
        }
    }
}
