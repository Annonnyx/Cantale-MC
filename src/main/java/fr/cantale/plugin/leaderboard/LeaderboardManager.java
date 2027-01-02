package fr.cantale.plugin.leaderboard;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.database.DatabaseManager;
import fr.cantale.plugin.util.PublicRankingExclusions;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class LeaderboardManager {

    private final CantalePlugin plugin;
    private final DatabaseManager databaseManager;

    public LeaderboardManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.databaseManager = plugin.getDatabaseManager();
    }

    public List<LeaderboardEntry> getTopKills(int limit) {
        List<LeaderboardEntry> entries = new ArrayList<>();
        String sql = "SELECT username, kills FROM players"
                + PublicRankingExclusions.whereExclude("username", "uuid")
                + " ORDER BY kills DESC LIMIT ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            
            int rank = 1;
            while (rs.next()) {
                entries.add(new LeaderboardEntry(
                    rank++,
                    rs.getString("username"),
                    rs.getInt("kills")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur lors de la récupération des top kills : " + e.getMessage());
        }
        
        return entries;
    }

    public List<LeaderboardEntry> getTopDeaths(int limit) {
        List<LeaderboardEntry> entries = new ArrayList<>();
        String sql = "SELECT username, deaths FROM players"
                + PublicRankingExclusions.whereExclude("username", "uuid")
                + " ORDER BY deaths DESC LIMIT ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            
            int rank = 1;
            while (rs.next()) {
                entries.add(new LeaderboardEntry(
                    rank++,
                    rs.getString("username"),
                    rs.getInt("deaths")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur lors de la récupération des top morts : " + e.getMessage());
        }
        
        return entries;
    }

    public List<LeaderboardEntry> getTopRichest(int limit) {
        List<LeaderboardEntry> entries = new ArrayList<>();
        String sql = "SELECT username, balance FROM " + fr.cantale.plugin.database.WealthPrivacy.PUBLIC_PLAYERS
                + PublicRankingExclusions.whereExclude("username", "uuid")
                + " ORDER BY balance DESC LIMIT ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            
            int rank = 1;
            while (rs.next()) {
                entries.add(new LeaderboardEntry(
                    rank++,
                    rs.getString("username"),
                    (int) rs.getDouble("balance")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur lors de la récupération des plus riches : " + e.getMessage());
        }
        
        return entries;
    }

    public List<FactionLeaderboardEntry> getTopFactions(int limit) {
        List<FactionLeaderboardEntry> entries = new ArrayList<>();
        String sql = "SELECT name, balance, power, prestige FROM factions"
                + PublicRankingExclusions.whereExcludeFaction("name", "tag")
                + " ORDER BY balance DESC LIMIT ?";
        
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            
            int rank = 1;
            while (rs.next()) {
                entries.add(new FactionLeaderboardEntry(
                    rank++,
                    rs.getString("name"),
                    (int) rs.getDouble("balance"),
                    rs.getInt("power"),
                    rs.getInt("prestige")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur lors de la récupération des top royaumes : " + e.getMessage());
        }
        
        return entries;
    }

    /** Classement factions par pouvoir (décroissant). */
    public List<FactionLeaderboardEntry> getTopFactionsByPower(int limit) {
        List<FactionLeaderboardEntry> entries = new ArrayList<>();
        String sql = "SELECT name, balance, power FROM factions"
                + PublicRankingExclusions.whereExcludeFaction("name", "tag")
                + " ORDER BY power DESC LIMIT ?";

        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();

            int rank = 1;
            while (rs.next()) {
                entries.add(new FactionLeaderboardEntry(
                    rank++,
                    rs.getString("name"),
                    (int) rs.getDouble("balance"),
                    rs.getInt("power")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur classement royaumes (power) : " + e.getMessage());
        }

        return entries;
    }

    /** Rang au classement pouvoir (1 = première), ou -1 si faction inconnue. */
    public int getFactionPowerRank(String factionName) {
        if (factionName == null || factionName.isBlank()) return -1;
        for (FactionLeaderboardEntry entry : getTopFactionsByPower(500)) {
            if (entry.getName().equalsIgnoreCase(factionName)) {
                return entry.getRank();
            }
        }
        return -1;
    }

    public List<LeaderboardEntry> getTopChatReactions(int limit) {
        List<LeaderboardEntry> entries = new ArrayList<>();
        String sql = "SELECT username, chat_reactions FROM players"
                + PublicRankingExclusions.whereExclude("username", "uuid")
                + " ORDER BY chat_reactions DESC LIMIT ?";

        try (Connection conn = databaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();

            int rank = 1;
            while (rs.next()) {
                entries.add(new LeaderboardEntry(
                    rank++,
                    rs.getString("username"),
                    rs.getInt("chat_reactions")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur lors de la récupération des top chat_reactions : " + e.getMessage());
        }

        return entries;
    }

    public static class LeaderboardEntry {
        private final int rank;
        private final String name;
        private final int value;

        public LeaderboardEntry(int rank, String name, int value) {
            this.rank = rank;
            this.name = name;
            this.value = value;
        }

        public int getRank() {
            return rank;
        }

        public String getName() {
            return name;
        }

        public int getValue() {
            return value;
        }
    }

    public static class FactionLeaderboardEntry {
        private final int rank;
        private final String name;
        private final int balance;
        private final int power;

        private final int prestige;

        public FactionLeaderboardEntry(int rank, String name, int balance, int power) {
            this(rank, name, balance, power, 0);
        }

        public FactionLeaderboardEntry(int rank, String name, int balance, int power, int prestige) {
            this.rank = rank;
            this.name = name;
            this.balance = balance;
            this.power = power;
            this.prestige = prestige;
        }

        public int getRank() {
            return rank;
        }

        public String getName() {
            return name;
        }

        public int getBalance() {
            return balance;
        }

        public int getPower() {
            return power;
        }

        public int getPrestige() {
            return prestige;
        }
    }
}
