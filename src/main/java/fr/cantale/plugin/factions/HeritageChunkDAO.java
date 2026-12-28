package fr.cantale.plugin.factions;

import fr.cantale.plugin.CantalePlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chunks patrimoine : indestructibles, y compris en guerre.
 */
public final class HeritageChunkDAO {

    public record HeritageChunk(String world, int chunkX, int chunkZ) {
        String key() {
            return world + "|" + chunkX + "|" + chunkZ;
        }
    }

    private final CantalePlugin plugin;
    private final Set<String> cache = ConcurrentHashMap.newKeySet();

    public HeritageChunkDAO(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        cache.clear();
        String sql = "SELECT world, chunk_x, chunk_z FROM heritage_chunks";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                cache.add(rs.getString("world") + "|" + rs.getInt("chunk_x") + "|" + rs.getInt("chunk_z"));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Patrimoine] chargement : " + e.getMessage());
        }
    }

    public boolean isHeritage(String world, int chunkX, int chunkZ) {
        return cache.contains(world + "|" + chunkX + "|" + chunkZ);
    }

    public boolean add(String world, int chunkX, int chunkZ) {
        String sql = "INSERT INTO heritage_chunks (world, chunk_x, chunk_z) VALUES (?, ?, ?)";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, world);
            stmt.setInt(2, chunkX);
            stmt.setInt(3, chunkZ);
            stmt.executeUpdate();
            cache.add(world + "|" + chunkX + "|" + chunkZ);
            return true;
        } catch (SQLException e) {
            plugin.getLogger().warning("[Patrimoine] ajout : " + e.getMessage());
            return false;
        }
    }

    public boolean remove(String world, int chunkX, int chunkZ) {
        String sql = "DELETE FROM heritage_chunks WHERE world = ? AND chunk_x = ? AND chunk_z = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, world);
            stmt.setInt(2, chunkX);
            stmt.setInt(3, chunkZ);
            boolean removed = stmt.executeUpdate() > 0;
            cache.remove(world + "|" + chunkX + "|" + chunkZ);
            return removed;
        } catch (SQLException e) {
            plugin.getLogger().warning("[Patrimoine] retrait : " + e.getMessage());
            return false;
        }
    }

    public List<HeritageChunk> list() {
        List<HeritageChunk> chunks = new ArrayList<>();
        for (String key : cache) {
            String[] parts = key.split("\\|");
            if (parts.length == 3) {
                chunks.add(new HeritageChunk(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
            }
        }
        return chunks;
    }
}
