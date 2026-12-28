package fr.cantale.plugin.teleport;

import fr.cantale.plugin.CantalePlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/** Slots de homes perso achetés au shop, en plus du quota de grade. */
public final class HomeSlotStore {

    private HomeSlotStore() {
    }

    public static int get(CantalePlugin plugin, UUID uuid) {
        if (plugin == null || uuid == null) {
            return 0;
        }
        String sql = "SELECT extra_home_slots FROM players WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return Math.max(0, rs.getInt("extra_home_slots"));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Homes] lecture slots extra : " + e.getMessage());
        }
        return 0;
    }

    public static boolean add(CantalePlugin plugin, UUID uuid) {
        if (plugin == null || uuid == null) {
            return false;
        }
        String sql = "UPDATE players SET extra_home_slots = extra_home_slots + 1 WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            return stmt.executeUpdate() == 1;
        } catch (SQLException e) {
            plugin.getLogger().warning("[Homes] écriture slots extra : " + e.getMessage());
            return false;
        }
    }
}
