package fr.cantale.plugin.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

/** Met à jour une seule propriété sans réinitialiser les tags ou les dates de récompense. */
public final class PlayerPermissionRepository {
    private PlayerPermissionRepository() {}

    public static void setRole(Connection conn, boolean sqlite, UUID uuid, String role) throws SQLException {
        String sql = "INSERT INTO player_permissions (uuid, role, updated_at) VALUES (?, ?, ?) "
                + (sqlite ? "ON CONFLICT(uuid) DO UPDATE SET role=excluded.role, updated_at=excluded.updated_at"
                          : "ON DUPLICATE KEY UPDATE role=VALUES(role), updated_at=VALUES(updated_at)");
        try (var stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            stmt.setString(2, role);
            stmt.setLong(3, java.time.Instant.now().getEpochSecond());
            stmt.executeUpdate();
        }
    }

    public static void setMonth(Connection conn, boolean sqlite, UUID uuid, String month) throws SQLException {
        String sql = "INSERT INTO player_permissions (uuid, role, updated_at, last_monthly_lives) VALUES (?, 'NONE', ?, ?) "
                + (sqlite ? "ON CONFLICT(uuid) DO UPDATE SET last_monthly_lives=excluded.last_monthly_lives"
                          : "ON DUPLICATE KEY UPDATE last_monthly_lives=VALUES(last_monthly_lives)");
        try (var stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            stmt.setLong(2, java.time.Instant.now().getEpochSecond());
            stmt.setString(3, month);
            stmt.executeUpdate();
        }
    }
}
