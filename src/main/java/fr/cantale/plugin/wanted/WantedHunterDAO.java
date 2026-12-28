package fr.cantale.plugin.wanted;

import fr.cantale.plugin.CantalePlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class WantedHunterDAO {

    private final CantalePlugin plugin;

    public WantedHunterDAO(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public static String createSql() {
        return """
                CREATE TABLE IF NOT EXISTS wanted_hunters (
                    uuid VARCHAR(36) PRIMARY KEY,
                    joined_at INTEGER NOT NULL
                )
                """;
    }

    public boolean join(UUID uuid) {
        String sql = plugin.getDatabaseManager().isSQLite()
                ? "INSERT OR IGNORE INTO wanted_hunters (uuid, joined_at) VALUES (?, ?)"
                : "INSERT IGNORE INTO wanted_hunters (uuid, joined_at) VALUES (?, ?)";
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) {
                return false;
            }
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, uuid.toString());
                stmt.setLong(2, System.currentTimeMillis() / 1000L);
                stmt.executeUpdate();
                return true;
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Wanted] join chasseur : " + e.getMessage());
            return false;
        }
    }

    public boolean leave(UUID uuid) {
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) {
                return false;
            }
            try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM wanted_hunters WHERE uuid = ?")) {
                stmt.setString(1, uuid.toString());
                return stmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Wanted] leave chasseur : " + e.getMessage());
            return false;
        }
    }

    public boolean isHunter(UUID uuid) {
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) {
                return false;
            }
            try (PreparedStatement stmt = conn.prepareStatement("SELECT 1 FROM wanted_hunters WHERE uuid = ?")) {
                stmt.setString(1, uuid.toString());
                try (ResultSet rs = stmt.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            return false;
        }
    }

    public List<UUID> allHunters() {
        List<UUID> out = new ArrayList<>();
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) {
                return out;
            }
            try (PreparedStatement stmt = conn.prepareStatement("SELECT uuid FROM wanted_hunters");
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    try {
                        out.add(UUID.fromString(rs.getString("uuid")));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Wanted] liste chasseurs : " + e.getMessage());
        }
        return out;
    }
}
