package fr.cantale.plugin.economy;

import fr.cantale.plugin.CantalePlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Solde unique de Couronnes. Jamais convertible en Cantox, jamais vendu comme Cantox.
 */
public final class CouronnesManager {

    private final CantalePlugin plugin;

    public CouronnesManager(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public int getBalance(UUID uuid) {
        if (uuid == null) {
            return 0;
        }
        String sql = "SELECT couronnes FROM players WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return Math.max(0, rs.getInt("couronnes"));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Couronnes] lecture : " + e.getMessage());
        }
        return 0;
    }

    public boolean deposit(UUID uuid, int amount) {
        if (uuid == null || amount <= 0) {
            return false;
        }
        return applyDelta(uuid, amount);
    }

    public boolean withdraw(UUID uuid, int amount) {
        if (uuid == null || amount <= 0) {
            return false;
        }
        return applyDelta(uuid, -amount);
    }

    public boolean hasQolSubscription(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        String sql = "SELECT qol_until FROM players WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getLong("qol_until") > (System.currentTimeMillis() / 1000L);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Couronnes] QoL : " + e.getMessage());
        }
        return false;
    }

    public void setQolUntil(UUID uuid, long epochSeconds) {
        if (uuid == null) {
            return;
        }
        String sql = "UPDATE players SET qol_until = ? WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, Math.max(0, epochSeconds));
            stmt.setString(2, uuid.toString());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Couronnes] écriture QoL : " + e.getMessage());
        }
    }

    private boolean applyDelta(UUID uuid, int delta) {
        String sql = "UPDATE players SET couronnes = couronnes + ? WHERE uuid = ? AND couronnes + ? >= 0";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, delta);
            stmt.setString(2, uuid.toString());
            stmt.setInt(3, delta);
            return stmt.executeUpdate() == 1;
        } catch (SQLException e) {
            plugin.getLogger().warning("[Couronnes] mouvement : " + e.getMessage());
            return false;
        }
    }
}
