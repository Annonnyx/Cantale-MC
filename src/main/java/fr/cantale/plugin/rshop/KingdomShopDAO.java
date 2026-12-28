package fr.cantale.plugin.rshop;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.util.ItemStackSerializer;
import org.bukkit.inventory.ItemStack;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class KingdomShopDAO {

    private final CantalePlugin plugin;

    public KingdomShopDAO(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public static String createSql(boolean sqlite) {
        String id = sqlite ? "INTEGER PRIMARY KEY AUTOINCREMENT" : "INTEGER PRIMARY KEY AUTO_INCREMENT";
        return """
                CREATE TABLE IF NOT EXISTS faction_shops (
                    id %s,
                    faction_id INTEGER NOT NULL,
                    world VARCHAR(255) NOT NULL,
                    x INTEGER NOT NULL,
                    y INTEGER NOT NULL,
                    z INTEGER NOT NULL,
                    item_blob TEXT,
                    unit_price REAL DEFAULT 0,
                    created_by VARCHAR(36),
                    UNIQUE(world, x, y, z)
                )
                """.formatted(id);
    }

    public List<KingdomShop> loadAll() {
        List<KingdomShop> shops = new ArrayList<>();
        String sql = "SELECT id, faction_id, world, x, y, z, item_blob, unit_price, created_by FROM faction_shops";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                shops.add(read(rs));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[RShop] chargement : " + e.getMessage());
        }
        return shops;
    }

    public KingdomShop insert(int factionId, String world, int x, int y, int z, String createdBy) {
        String sql = "INSERT INTO faction_shops (faction_id, world, x, y, z, item_blob, unit_price, created_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, factionId);
            stmt.setString(2, world);
            stmt.setInt(3, x);
            stmt.setInt(4, y);
            stmt.setInt(5, z);
            stmt.setString(6, "");
            stmt.setDouble(7, 0);
            stmt.setString(8, createdBy);
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return new KingdomShop(keys.getInt(1), factionId, world, x, y, z, null, 0, createdBy);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[RShop] création : " + e.getMessage());
        }
        return findAt(world, x, y, z);
    }

    public void updateOffer(int id, ItemStack template, double unitPrice) {
        String sql = "UPDATE faction_shops SET item_blob = ?, unit_price = ? WHERE id = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, serialize(template));
            stmt.setDouble(2, unitPrice);
            stmt.setInt(3, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[RShop] mise à jour : " + e.getMessage());
        }
    }

    public void delete(int id) {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM faction_shops WHERE id = ?")) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[RShop] suppression : " + e.getMessage());
        }
    }

    public void deleteFaction(int factionId) {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM faction_shops WHERE faction_id = ?")) {
            stmt.setInt(1, factionId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[RShop] suppression royaume : " + e.getMessage());
        }
    }

    public KingdomShop findAt(String world, int x, int y, int z) {
        String sql = "SELECT id, faction_id, world, x, y, z, item_blob, unit_price, created_by FROM faction_shops WHERE world = ? AND x = ? AND y = ? AND z = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, world);
            stmt.setInt(2, x);
            stmt.setInt(3, y);
            stmt.setInt(4, z);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return read(rs);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[RShop] lecture : " + e.getMessage());
        }
        return null;
    }

    private KingdomShop read(ResultSet rs) throws SQLException {
        return new KingdomShop(
                rs.getInt("id"),
                rs.getInt("faction_id"),
                rs.getString("world"),
                rs.getInt("x"),
                rs.getInt("y"),
                rs.getInt("z"),
                deserialize(rs.getString("item_blob")),
                rs.getDouble("unit_price"),
                rs.getString("created_by")
        );
    }

    private static String serialize(ItemStack template) {
        if (template == null || template.getType().isAir()) {
            return "";
        }
        ItemStack one = template.clone();
        one.setAmount(1);
        return ItemStackSerializer.toBase64(new ItemStack[]{one});
    }

    private static ItemStack deserialize(String blob) {
        ItemStack[] items = ItemStackSerializer.fromBase64(blob);
        if (items == null || items.length == 0 || items[0] == null || items[0].getType().isAir()) {
            return null;
        }
        ItemStack one = items[0].clone();
        one.setAmount(1);
        return one;
    }
}
