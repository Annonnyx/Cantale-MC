package fr.cantale.plugin.factions;

import fr.cantale.plugin.CantalePlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class FactionHomeDAO {

    private final CantalePlugin plugin;

    public FactionHomeDAO(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public List<FactionHome> list(int factionId) {
        List<FactionHome> homes = new ArrayList<>();
        String sql = "SELECT id, faction_id, name, world, x, y, z FROM faction_homes WHERE faction_id = ? ORDER BY name";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, factionId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                homes.add(read(rs));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Homes royaume] liste : " + e.getMessage());
        }
        return homes;
    }

    public FactionHome find(int factionId, String name) {
        String sql = "SELECT id, faction_id, name, world, x, y, z FROM faction_homes WHERE faction_id = ? AND LOWER(name) = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, factionId);
            stmt.setString(2, name.toLowerCase(Locale.ROOT));
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return read(rs);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Homes royaume] lecture : " + e.getMessage());
        }
        return null;
    }

    public boolean upsert(int factionId, UUID setter, String name, String world, double x, double y, double z) {
        FactionHome existing = find(factionId, name);
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (existing != null) {
                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE faction_homes SET world = ?, x = ?, y = ?, z = ?, player_uuid = ? WHERE id = ?")) {
                    stmt.setString(1, world);
                    stmt.setDouble(2, x);
                    stmt.setDouble(3, y);
                    stmt.setDouble(4, z);
                    stmt.setString(5, setter.toString());
                    stmt.setInt(6, existing.id());
                    stmt.executeUpdate();
                }
                return true;
            }
            try (PreparedStatement stmt = conn.prepareStatement(
                    "INSERT INTO faction_homes (faction_id, player_uuid, name, world, x, y, z) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                stmt.setInt(1, factionId);
                stmt.setString(2, setter.toString());
                stmt.setString(3, name);
                stmt.setString(4, world);
                stmt.setDouble(5, x);
                stmt.setDouble(6, y);
                stmt.setDouble(7, z);
                stmt.executeUpdate();
            }
            return true;
        } catch (SQLException e) {
            plugin.getLogger().warning("[Homes royaume] écriture : " + e.getMessage());
            return false;
        }
    }

    public boolean delete(int factionId, String name) {
        String sql = "DELETE FROM faction_homes WHERE faction_id = ? AND LOWER(name) = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, factionId);
            stmt.setString(2, name.toLowerCase(Locale.ROOT));
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            plugin.getLogger().warning("[Homes royaume] suppression : " + e.getMessage());
            return false;
        }
    }

    private static FactionHome read(ResultSet rs) throws SQLException {
        return new FactionHome(
                rs.getInt("id"),
                rs.getInt("faction_id"),
                rs.getString("name"),
                rs.getString("world"),
                rs.getDouble("x"),
                rs.getDouble("y"),
                rs.getDouble("z"));
    }
}
