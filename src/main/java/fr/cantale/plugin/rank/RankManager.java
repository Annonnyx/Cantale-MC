package fr.cantale.plugin.rank;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.database.DailyClaimRepository;
import fr.cantale.plugin.database.PlayerPermissionRepository;
import org.bukkit.entity.Player;

import java.sql.*;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RankManager {

    private final CantalePlugin plugin;
    /** NONE est un grade valide : on le cache aussi (pas de SQL à chaque PlayerMoveEvent). */
    private final Map<UUID, PlayerRank> rankCache = new ConcurrentHashMap<>();

    public RankManager(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public PlayerRank getRank(Player player) {
        return getRank(player.getUniqueId());
    }

    public PlayerRank getRank(UUID uuid) {
        PlayerRank cached = rankCache.get(uuid);
        if (cached != null) {
            return cached;
        }
        String sql = "SELECT role FROM player_permissions WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                PlayerRank rank = PlayerRank.fromString(rs.getString("role"));
                rankCache.put(uuid, rank);
                return rank;
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur getRank: " + e.getMessage());
            return PlayerRank.NONE;
        }
        rankCache.put(uuid, PlayerRank.NONE);
        return PlayerRank.NONE;
    }

    public boolean setRank(UUID uuid, PlayerRank rank) {
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            PlayerPermissionRepository.setRole(conn, plugin.getDatabaseManager().isSQLite(), uuid, rank.name());
            rankCache.put(uuid, rank);
            return true;
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur setRank: " + e.getMessage());
            return false;
        }
    }

    public boolean removeRank(UUID uuid) {
        return setRank(uuid, PlayerRank.NONE);
    }

    /** Relit le SQL au prochain getRank (join : grade éventuellement changé hors-ligne). */
    public void invalidate(UUID uuid) {
        rankCache.remove(uuid);
    }

    /**
     * Grant monthly VIE items to Aventurier and Héros players.
     * Returns the number of items granted, or 0 if not applicable/already claimed.
     */
    public int grantMonthlyLives(Player player) {
        if (!plugin.getConfigManager().isLivesGameplayEnabled()) {
            return 0;
        }
        PlayerRank rank = getRank(player);
        if (!rank.hasMonthlyLives()) return 0;

        String currentMonth = LocalDate.now().withDayOfMonth(1).toString();
        String lastClaim = getLastMonthlyLivesClaim(player.getUniqueId());

        if (currentMonth.equals(lastClaim)) return 0; // Already claimed this month

        int livesCount = rank.getMonthlyLives();
        fr.cantale.plugin.custom.CustomItemManager itemManager = plugin.getCustomItemManager();
        org.bukkit.inventory.ItemStack vieItem = itemManager.createCustomItem(fr.cantale.plugin.custom.CustomItemType.VIE);

        // Give items to player (drop if inventory full)
        for (int i = 0; i < livesCount; i++) {
            if (player.getInventory().firstEmpty() != -1) {
                player.getInventory().addItem(vieItem.clone());
            } else {
                player.getWorld().dropItemNaturally(player.getLocation(), vieItem.clone());
            }
        }

        setLastMonthlyLivesClaim(player.getUniqueId(), currentMonth);
        return livesCount;
    }

    private String getLastMonthlyLivesClaim(UUID uuid) {
        String sql = "SELECT last_monthly_lives FROM player_permissions WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getString("last_monthly_lives");
            }
        } catch (SQLException e) {
            // Column might not exist yet
        }
        return null;
    }

    private void setLastMonthlyLivesClaim(UUID uuid, String month) {
        ensureMonthlyLivesColumn();

        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            PlayerPermissionRepository.setMonth(conn, plugin.getDatabaseManager().isSQLite(), uuid, month);
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur setLastMonthlyLivesClaim: " + e.getMessage());
        }
    }

    private void ensureMonthlyLivesColumn() {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE player_permissions ADD COLUMN last_monthly_lives TEXT DEFAULT NULL");
        } catch (SQLException e) {
            // Column already exists — ignore
        }
    }

    public DailyClaimRepository.Result claimDaily(UUID uuid, int amount) {
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            return DailyClaimRepository.grant(conn, plugin.getDatabaseManager().isSQLite(), uuid,
                    amount, java.time.Clock.systemDefaultZone());
        } catch (SQLException error) {
            plugin.getLogger().warning("[Daily] Vérification ou crédit indisponible : " + error.getSQLState());
            return DailyClaimRepository.Result.UNAVAILABLE;
        }
    }
}
