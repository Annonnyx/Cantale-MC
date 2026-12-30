package fr.cantale.plugin.teleport;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.database.WarpSchema;
import org.bukkit.Location;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class WarpDAO {

    private final CantalePlugin plugin;

    public WarpDAO(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    private Connection connection() throws SQLException {
        Connection db = plugin.getDatabaseManager().getConnection();
        if (db == null) throw new SQLException("Base indisponible");
        return db;
    }

    public int createWarp(Warp warp) {
        String sql = "INSERT INTO warps (name, world, x, y, z, yaw, pitch, is_event, is_active, created_at, pvp_radius) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = connection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            Location spawn = warp.getLocation();
            stmt.setString(1, warp.getName());
            stmt.setString(2, spawn.getWorld().getName());
            stmt.setDouble(3, spawn.getX());
            stmt.setDouble(4, spawn.getY());
            stmt.setDouble(5, spawn.getZ());
            stmt.setFloat(6, spawn.getYaw());
            stmt.setFloat(7, spawn.getPitch());
            stmt.setBoolean(8, warp.isEvent());
            stmt.setBoolean(9, warp.isActive());
            stmt.setLong(10, warp.getCreatedAt());
            stmt.setInt(11, warp.getPvpRadius());
            stmt.executeUpdate();

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur createWarp : " + e.getMessage());
        }
        return -1;
    }

    public Warp getWarp(int id) {
        String sql = "SELECT * FROM warps WHERE id = ?";
        try (Connection conn = connection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return extractWarp(rs);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur getWarp : " + e.getMessage());
        }
        return null;
    }

    public List<Warp> getAllWarps() {
        List<Warp> warps = new ArrayList<>();
        String sql = "SELECT * FROM warps";
        try (Connection conn = connection();
             Statement stmt = conn.createStatement()) {
            WarpSchema.migrate(conn);
            ResultSet rs = stmt.executeQuery(sql);
            while (rs.next()) {
                warps.add(extractWarp(rs));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur getAllWarps : " + e.getMessage());
        }
        return warps;
    }

    public boolean updateWarp(Warp warp) {
        String sql = "UPDATE warps SET is_active=?, pvp_radius=?, world=?, x=?, y=?, z=?, yaw=?, pitch=? WHERE id=?";
        Location loc = warp.getLocation();
        try (Connection conn = connection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBoolean(1, warp.isActive());
            stmt.setInt(2, warp.getPvpRadius());
            stmt.setString(3, loc.getWorld().getName());
            stmt.setDouble(4, loc.getX());
            stmt.setDouble(5, loc.getY());
            stmt.setDouble(6, loc.getZ());
            stmt.setFloat(7, loc.getYaw());
            stmt.setFloat(8, loc.getPitch());
            stmt.setInt(9, warp.getId());
            return stmt.executeUpdate() == 1;
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur updateWarp : " + e.getMessage());
            return false;
        }
    }

    public boolean deleteWarp(int id) {
        try (Connection conn = connection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM warps WHERE id = ?")) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() == 1;
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur deleteWarp : " + e.getMessage());
            return false;
        }
    }

    private Warp extractWarp(ResultSet rs) throws SQLException {
        return new Warp(
                rs.getInt("id"),
                rs.getString("name"),
                new Location(
                        plugin.getServer().getWorld(rs.getString("world")),
                        rs.getDouble("x"),
                        rs.getDouble("y"),
                        rs.getDouble("z"),
                        rs.getFloat("yaw"),
                        rs.getFloat("pitch")
                ),
                rs.getBoolean("is_event"),
                rs.getBoolean("is_active"),
                rs.getLong("created_at"), rs.getInt("pvp_radius")
        );
    }
}
