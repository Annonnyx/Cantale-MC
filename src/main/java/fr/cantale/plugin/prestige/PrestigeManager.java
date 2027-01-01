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
        if (uuid == null || amount <= 0) return;
        try (Connection db = plugin.getDatabaseManager().getConnection()) {
            if (db != null) PrestigePromotion.earn(db, plugin.getDatabaseManager().isSQLite(), uuid, amount);
        } catch (SQLException e) {
            plugin.getLogger().severe("[Prestige] points : " + e.getMessage());
        }
    }

    public PrestigePromotion.Status status(UUID uuid) {
        try (Connection db = plugin.getDatabaseManager().getConnection()) {
            return db == null ? null : PrestigePromotion.status(db, uuid);
        } catch (SQLException e) {
            plugin.getLogger().warning("[Prestige] profil : " + e.getMessage());
            return null;
        }
    }

    public boolean promote(UUID uuid, PrestigePromotion.Requirement expected) {
        int categories = plugin.getCollectionManager().qualified(uuid, expected.collectionTier()).size();
        try (Connection db = plugin.getDatabaseManager().getConnection()) {
            return db != null && PrestigePromotion.purchase(db, uuid, expected.tier(), categories);
        } catch (SQLException e) {
            plugin.getLogger().severe("[Prestige] achat annulé : " + e.getMessage());
            return false;
        }
    }

    public void addKingdomPoints(Faction faction, int amount) {
        if (faction == null || amount <= 0) return;
        try (var db = plugin.getDatabaseManager().getConnection()) {
            if (db != null) faction.setPrestige(KingdomPromotion.earn(db, faction.getId(), amount));
        } catch (SQLException e) {
            plugin.getLogger().severe("[Prestige] points du royaume " + e.getMessage());
        }
    }

    public KingdomPromotion.State kingdom(int id) {
        try (var db = plugin.getDatabaseManager().getConnection()) {
            return db == null ? null : KingdomPromotion.read(db, id);
        } catch (SQLException e) {
            plugin.getLogger().warning("[Prestige] lecture du royaume " + e.getMessage());
            return null;
        }
    }

    public boolean promoteKingdom(org.bukkit.entity.Player player, int id, int requested) {
        var faction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (faction == null || faction.getId() != id || !faction.isLeader(player.getUniqueId())) return false;
        try (var db = plugin.getDatabaseManager().getConnection()) {
            if (db == null) return false;
            var result = KingdomPromotion.purchase(db, id, player.getUniqueId(), player.getName(), requested);
            if (result == null) return false;
            faction.setPrestige(result.points());
            faction.setBalance(result.bank());
            return true;
        } catch (SQLException e) {
            plugin.getLogger().severe("[Prestige] achat du royaume annulé " + e.getMessage());
            return false;
        }
    }
}
