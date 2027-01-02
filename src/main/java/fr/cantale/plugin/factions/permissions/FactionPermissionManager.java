package fr.cantale.plugin.factions.permissions;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.factions.FactionRank;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Permissions de royaume : défauts S1 + overrides persistés dans {@code faction_permissions}.
 */
public class FactionPermissionManager {

    private final CantalePlugin plugin;
    private final Map<Integer, Map<FactionRank, Map<FactionPermission, Boolean>>> overrides = new ConcurrentHashMap<>();

    public FactionPermissionManager() {
        this.plugin = null;
    }

    public FactionPermissionManager(CantalePlugin plugin) {
        this.plugin = plugin;
        loadAll();
    }

    public boolean hasPermission(int factionId, FactionRank rank, FactionPermission perm) {
        if (rank == FactionRank.LEADER) {
            return perm != FactionPermission.SECRET && perm != FactionPermission.RAID;
        }
        if (rank == null || perm == null) {
            return false;
        }
        Boolean override = overrideOf(factionId, rank, perm);
        if (override != null) {
            return override;
        }
        return FactionPermissions.has(rank, perm);
    }

    public boolean hasPermission(Faction faction, UUID playerUuid, FactionPermission perm) {
        if (faction == null || playerUuid == null) {
            return false;
        }
        if (faction.isLeader(playerUuid)) {
            return perm != FactionPermission.SECRET && perm != FactionPermission.RAID;
        }
        return hasPermission(faction.getId(), faction.getMemberRank(playerUuid), perm);
    }

    public Map<FactionPermission, Boolean> getPermissions(int factionId, FactionRank rank) {
        Map<FactionPermission, Boolean> result = new EnumMap<>(FactionPermission.class);
        for (FactionPermission perm : FactionPermission.values()) {
            result.put(perm, hasPermission(factionId, rank, perm));
        }
        return result;
    }

    public boolean setPermission(int factionId, FactionRank rank, FactionPermission perm, boolean value) {
        if (rank == null || perm == null || rank == FactionRank.LEADER) {
            return false;
        }
        if (perm == FactionPermission.SECRET || perm == FactionPermission.RAID) {
            return false;
        }
        if (!persist(factionId, rank, perm, value)) return false;
        overrides.computeIfAbsent(factionId, id -> new ConcurrentHashMap<>())
                .computeIfAbsent(rank, r -> new ConcurrentHashMap<>())
                .put(perm, value);
        return true;
    }

    public boolean allowsPublicFarming(int factionId) {
        return hasPermission(factionId, FactionRank.RECRUIT, FactionPermission.CULTURES);
    }

    private Boolean overrideOf(int factionId, FactionRank rank, FactionPermission perm) {
        Map<FactionRank, Map<FactionPermission, Boolean>> byRank = overrides.get(factionId);
        if (byRank == null) {
            return null;
        }
        Map<FactionPermission, Boolean> byPerm = byRank.get(rank);
        if (byPerm == null) {
            return null;
        }
        return byPerm.get(perm);
    }

    private void loadAll() {
        if (plugin == null || plugin.getDatabaseManager() == null) {
            return;
        }
        String sql = "SELECT faction_id, `rank`, permission, value FROM faction_permissions";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                FactionRank rank = FactionRank.fromString(rs.getString("rank"));
                FactionPermission perm = FactionPermission.fromString(rs.getString("permission"));
                if (rank == null || perm == null) {
                    continue;
                }
                boolean value = parseValue(rs.getString("value"));
                overrides.computeIfAbsent(rs.getInt("faction_id"), id -> new ConcurrentHashMap<>())
                        .computeIfAbsent(rank, r -> new ConcurrentHashMap<>())
                        .put(perm, value);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Perms royaume] chargement : " + e.getMessage());
        }
    }

    private boolean persist(int factionId, FactionRank rank, FactionPermission perm, boolean value) {
        if (plugin==null) return true;
        if (plugin.getDatabaseManager()==null) return false;
        String sql = plugin.getDatabaseManager().upsertSql(
                "faction_permissions (faction_id, `rank`, permission, value)",
                "?, ?, ?, ?",
                "value = VALUES(value)");
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, factionId);
            stmt.setString(2, rank.name());
            stmt.setString(3, perm.storageKey());
            stmt.setString(4, value ? "true" : "false");
            stmt.executeUpdate();
            return true;
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().warning("[Perms royaume] écriture : " + e.getMessage());
            return false;
        }
    }

    private static boolean parseValue(String raw) {
        if (raw == null) {
            return false;
        }
        return raw.equalsIgnoreCase("true") || raw.equals("1") || raw.equalsIgnoreCase("yes");
    }
}
