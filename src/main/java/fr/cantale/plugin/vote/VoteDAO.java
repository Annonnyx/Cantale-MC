package fr.cantale.plugin.vote;

import fr.cantale.plugin.util.PublicRankingExclusions;
import fr.cantale.plugin.CantalePlugin;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * DAO du système de votes (Votifier).
 * Gère la persistance des votes individuels, des stats agrégées par joueur,
 * et la file des votes en attente (pour livraison à la prochaine connexion).
 */
public class VoteDAO {

    private final CantalePlugin plugin;

    public VoteDAO(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    private Connection connection() throws SQLException {
        Connection conn = plugin.getDatabaseManager().getConnection();
        if (conn == null) throw new SQLException("Base de votes indisponible");
        return conn;
    }

    /** Récupère tous les votes non délivrés d'un joueur (typiquement à la connexion). */
    public List<PendingVote> getPendingVotes(UUID playerUuid) {
        List<PendingVote> result = new ArrayList<>();
        String sql = "SELECT id, site, tier, reward_summary, voted_at FROM votes WHERE player_uuid = ? AND delivered = 0 ORDER BY voted_at ASC";
        try (Connection conn = connection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, playerUuid.toString());
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                result.add(new PendingVote(
                        rs.getLong("id"),
                        rs.getString("site"),
                        rs.getString("tier"),
                        rs.getString("reward_summary"),
                        rs.getLong("voted_at")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("VoteDAO.getPendingVotes : " + e.getMessage());
        }
        return result;
    }

    public boolean claim(long voteId, UUID player) {
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            return VoteRepository.claim(conn, voteId, player);
        } catch (SQLException e) {
            plugin.getLogger().warning("[Vote] Réservation impossible #" + voteId + " : " + e.getMessage());
            return false;
        }
    }

    public int countPending(UUID playerUuid) {
        String sql = "SELECT COUNT(*) FROM votes WHERE player_uuid = ? AND delivered = 0";
        try (Connection conn = connection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, playerUuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            plugin.getLogger().severe("VoteDAO.countPending : " + e.getMessage());
        }
        return 0;
    }

    public VoteStats getStats(UUID playerUuid) {
        String sql = "SELECT * FROM vote_stats WHERE player_uuid = ?";
        try (Connection conn = connection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, playerUuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new VoteStats(
                        playerUuid,
                        rs.getString("player_name"),
                        rs.getInt("total_votes"),
                        rs.getInt("streak_days"),
                        rs.getLong("last_vote_day"),
                        rs.getLong("last_vote_at"),
                        rs.getInt("monthly_votes"),
                        rs.getInt("last_month")
                );
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("VoteDAO.getStats : " + e.getMessage());
        }
        return null;
    }

    public List<VoteStats> getTopVoters(int limit) {
        List<VoteStats> result = new ArrayList<>();
        String sql = "SELECT * FROM vote_stats"
                + PublicRankingExclusions.whereExclude("player_name", "player_uuid")
                + " ORDER BY total_votes DESC LIMIT ?";
        try (Connection conn = connection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                result.add(new VoteStats(
                        UUID.fromString(rs.getString("player_uuid")),
                        rs.getString("player_name"),
                        rs.getInt("total_votes"),
                        rs.getInt("streak_days"),
                        rs.getLong("last_vote_day"),
                        rs.getLong("last_vote_at"),
                        rs.getInt("monthly_votes"),
                        rs.getInt("last_month")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("VoteDAO.getTopVoters : " + e.getMessage());
        }
        return result;
    }

    public int getTotalVotesCount() {
        String sql = "SELECT COUNT(*) FROM votes";
        try (Connection conn = connection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            plugin.getLogger().severe("VoteDAO.getTotalVotesCount : " + e.getMessage());
        }
        return 0;
    }

    /**
     * Marque un identifiant de vote externe comme traité.
     * @return true si c'est un nouveau vote (à récompenser), false s'il était déjà vu
     */
    public boolean tryMarkExternalVoteProcessed(String site, String externalId, String playerName) {
        if (site == null || site.isBlank() || externalId == null || externalId.isBlank()) return false;
        String sql = isMariaDB()
                ? "INSERT IGNORE INTO vote_external_ids (site, external_id, player_name, claimed_at) VALUES (?, ?, ?, ?)"
                : "INSERT OR IGNORE INTO vote_external_ids (site, external_id, player_name, claimed_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = connection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, site);
            stmt.setString(2, externalId);
            stmt.setString(3, playerName);
            stmt.setLong(4, System.currentTimeMillis() / 1000L);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            plugin.getLogger().severe("VoteDAO.tryMarkExternalVoteProcessed : " + e.getMessage());
            return false;
        }
    }

    /**
     * Récupère le top mensuel pour un mois donné (format YYYYMM).
     */
    public List<VoteStats> getMonthlyTop(int month, int limit) {
        List<VoteStats> result = new ArrayList<>();
        String sql = "SELECT * FROM vote_stats WHERE last_month = ?"
                + PublicRankingExclusions.andExclude("player_name", "player_uuid")
                + " ORDER BY monthly_votes DESC LIMIT ?";
        try (Connection conn = connection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, month);
            stmt.setInt(2, limit);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                result.add(new VoteStats(
                        UUID.fromString(rs.getString("player_uuid")),
                        rs.getString("player_name"),
                        rs.getInt("total_votes"),
                        rs.getInt("streak_days"),
                        rs.getLong("last_vote_day"),
                        rs.getLong("last_vote_at"),
                        rs.getInt("monthly_votes"),
                        rs.getInt("last_month")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("VoteDAO.getMonthlyTop : " + e.getMessage());
        }
        return result;
    }

    /**
     * Détecte si la base de données utilise le dialecte MariaDB/MySQL.
     */
    private boolean isMariaDB() {
        return plugin.getDatabaseManager() != null && plugin.getDatabaseManager().isMariaDB();
    }

    /** Vote livré au joueur quand il revient en ligne. */
    public record PendingVote(long id, String site, String tier, String rewardSummary, long votedAt) {}

    /** Stats agrégées par joueur. */
    public record VoteStats(UUID uuid, String name, int totalVotes, int streakDays,
                            long lastVoteDay, long lastVoteAt, int monthlyVotes, int lastMonth) {

        public VoteStats(UUID uuid, String name, int totalVotes, int streakDays,
                         long lastVoteDay, long lastVoteAt) {
            this(uuid, name, totalVotes, streakDays, lastVoteDay, lastVoteAt, 0, 0);
        }
    }
}
