package fr.cantale.plugin.leaderboard;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.database.PlayerDAO;
import fr.cantale.plugin.factions.Faction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Quatre classements de royaume S1. Votes d'ambiance plafonnés à 5 %.
 */
public final class KingdomRankingManager {

    public enum Board { PVP, BUILD, ECO, EVENTS }

    public record Entry(int rank, int factionId, String name, double score) {
    }

    private final CantalePlugin plugin;

    public KingdomRankingManager(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public static String createSql() {
        return """
                CREATE TABLE IF NOT EXISTS kingdom_rankings (
                    faction_id INTEGER PRIMARY KEY,
                    pvp REAL DEFAULT 0,
                    build_score REAL DEFAULT 0,
                    events REAL DEFAULT 0,
                    votes_pvp REAL DEFAULT 0,
                    votes_build REAL DEFAULT 0,
                    votes_eco REAL DEFAULT 0,
                    votes_events REAL DEFAULT 0
                )
                """;
    }

    public void addPvp(int factionId, double amount) {
        add(factionId, "pvp", amount);
    }

    public void addEvents(int factionId, double amount) {
        add(factionId, "events", amount);
    }

    public void setBuildScore(int factionId, double originality, double technique, double size, double finish) {
        double total = clamp25(originality) + clamp25(technique) + clamp25(size) + clamp25(finish);
        ensure(factionId);
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "UPDATE kingdom_rankings SET build_score = ? WHERE faction_id = ?")) {
            stmt.setDouble(1, total);
            stmt.setInt(2, factionId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Top] build : " + e.getMessage());
        }
    }

    public void addVote(int factionId, Board board, double amount) {
        String col = switch (board) {
            case PVP -> "votes_pvp";
            case BUILD -> "votes_build";
            case ECO -> "votes_eco";
            case EVENTS -> "votes_events";
        };
        add(factionId, col, amount);
    }

    public List<Entry> top(Board board, int limit) {
        List<Entry> raw = new ArrayList<>();
        for (Faction faction : plugin.getFactionManager().getAllFactions()) {
            raw.add(new Entry(0, faction.getId(), faction.getName(), score(faction, board)));
        }
        raw.sort(Comparator.comparingDouble(Entry::score).reversed());
        List<Entry> out = new ArrayList<>();
        int rank = 1;
        for (Entry entry : raw) {
            if (rank > limit) {
                break;
            }
            out.add(new Entry(rank++, entry.factionId(), entry.name(), entry.score()));
        }
        return out;
    }

    public double score(Faction faction, Board board) {
        Row row = load(faction.getId());
        double base = switch (board) {
            case PVP -> row.pvp;
            case BUILD -> row.build;
            case ECO -> economyScore(faction);
            case EVENTS -> row.events;
        };
        double votes = switch (board) {
            case PVP -> row.votesPvp;
            case BUILD -> row.votesBuild;
            case ECO -> row.votesEco;
            case EVENTS -> row.votesEvents;
        };
        return applyVoteCap(base, votes);
    }

    public static double applyVoteCap(double base, double votes) {
        if (base <= 0) {
            return Math.max(0, votes);
        }
        return base + Math.min(Math.max(0, votes), base * 0.05);
    }

    private double economyScore(Faction faction) {
        double total = Math.max(0, faction.getBalance());
        PlayerDAO dao = plugin.getPlayerDAO();
        if (dao == null) {
            return total;
        }
        for (UUID member : faction.getMembers()) {
            total += Math.max(0, dao.getBalance(member));
        }
        return total;
    }

    private void add(int factionId, String column, double amount) {
        if (amount == 0) {
            return;
        }
        ensure(factionId);
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "UPDATE kingdom_rankings SET " + column + " = " + column + " + ? WHERE faction_id = ?")) {
            stmt.setDouble(1, amount);
            stmt.setInt(2, factionId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Top] add : " + e.getMessage());
        }
    }

    private void ensure(int factionId) {
        String sql = plugin.getDatabaseManager().isSQLite()
                ? "INSERT OR IGNORE INTO kingdom_rankings (faction_id) VALUES (?)"
                : "INSERT IGNORE INTO kingdom_rankings (faction_id) VALUES (?)";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, factionId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Top] ensure : " + e.getMessage());
        }
    }

    private Row load(int factionId) {
        ensure(factionId);
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT * FROM kingdom_rankings WHERE faction_id = ?")) {
            stmt.setInt(1, factionId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Row(
                        rs.getDouble("pvp"),
                        rs.getDouble("build_score"),
                        rs.getDouble("events"),
                        rs.getDouble("votes_pvp"),
                        rs.getDouble("votes_build"),
                        rs.getDouble("votes_eco"),
                        rs.getDouble("votes_events"));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Top] load : " + e.getMessage());
        }
        return new Row(0, 0, 0, 0, 0, 0, 0);
    }

    private static double clamp25(double value) {
        return Math.max(0, Math.min(25, value));
    }

    private record Row(double pvp, double build, double events,
                       double votesPvp, double votesBuild, double votesEco, double votesEvents) {
    }
}
