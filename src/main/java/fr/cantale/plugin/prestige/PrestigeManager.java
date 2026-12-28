package fr.cantale.plugin.prestige;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public final class PrestigeManager {

    private final CantalePlugin plugin;

    public PrestigeManager(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public int getPlayerPoints(UUID uuid) {
        String sql = "SELECT points FROM player_prestige WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return Math.max(0, rs.getInt("points"));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Prestige] lecture joueur : " + e.getMessage());
        }
        return 0;
    }

    public void addPlayerPoints(UUID uuid, int amount) {
        if (uuid == null || amount <= 0) {
            return;
        }
        int before = getPlayerPoints(uuid);
        int next = before + amount;
        String sql = plugin.getDatabaseManager().upsertSql(
                "player_prestige (uuid, points)",
                "?, ?",
                "points = VALUES(points)");
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            stmt.setInt(2, next);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Prestige] écriture joueur : " + e.getMessage());
            return;
        }
        grantTierCouronnes(uuid, next);
    }

    private void grantTierCouronnes(UUID uuid, int points) {
        if (plugin.getCouronnesManager() == null) {
            return;
        }
        int tier = PrestigeRules.playerTier(points);
        int rewarded = readCrownTier(uuid);
        int gained = 0;
        for (int nextTier = rewarded + 1; nextTier <= tier; nextTier++) {
            gained += PrestigeRules.couronnesForPlayerTier(nextTier);
        }
        if (gained > 0) {
            plugin.getCouronnesManager().deposit(uuid, gained);
            org.bukkit.entity.Player online = plugin.getServer().getPlayer(uuid);
            if (online != null) {
                online.sendMessage("§8[§6Prestige§8] §d+" + gained + " Couronnes §7(palier P" + tier + ").");
            }
        }
        if (tier > rewarded) {
            writeCrownTier(uuid, tier);
        }
    }

    private int readCrownTier(UUID uuid) {
        String sql = "SELECT prestige_crown_tier FROM players WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return Math.max(0, rs.getInt("prestige_crown_tier"));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Prestige] lecture palier Couronnes : " + e.getMessage());
        }
        return 0;
    }

    private void writeCrownTier(UUID uuid, int tier) {
        String sql = "UPDATE players SET prestige_crown_tier = ? WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, Math.max(0, tier));
            stmt.setString(2, uuid.toString());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Prestige] écriture palier Couronnes : " + e.getMessage());
        }
    }

    public void addKingdomPoints(Faction faction, int amount) {
        if (faction == null || amount <= 0) {
            return;
        }
        int next = Math.max(0, faction.getPrestige()) + amount;
        faction.setPrestige(next);
        String sql = "UPDATE factions SET prestige = ? WHERE id = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, next);
            stmt.setInt(2, faction.getId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Prestige] écriture royaume : " + e.getMessage());
        }
    }
}
