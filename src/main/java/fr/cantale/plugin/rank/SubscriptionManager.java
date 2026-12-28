package fr.cantale.plugin.rank;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.boutique.RouletteRules;
import fr.cantale.plugin.crate.CrateType;
import fr.cantale.plugin.database.PlayerDAO;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Abonnements boutique à durée, séparés du /rank staff.
 */
public final class SubscriptionManager {

    private final CantalePlugin plugin;

    public SubscriptionManager(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public PlayerRank paidRank(UUID uuid) {
        return activeRank(uuid, "sub_rank", "sub_until");
    }

    public PlayerRank rouletteRank(UUID uuid) {
        return activeRank(uuid, "roulette_rank", "roulette_until");
    }

    /** Grade d'abonnement effectif : le plus haut entre abo payant et lot roulette. */
    public PlayerRank perkRank(UUID uuid) {
        return SubscriptionRules.higher(paidRank(uuid), rouletteRank(uuid));
    }

    public PlayerRank displayRank(UUID uuid) {
        PlayerRank staff = plugin.getRankManager() == null ? PlayerRank.NONE : plugin.getRankManager().getRank(uuid);
        if (staff != null && staff.isStaff()) {
            return staff;
        }
        PlayerRank perk = perkRank(uuid);
        if (SubscriptionRules.isPaid(perk)) {
            return perk;
        }
        return staff == null ? PlayerRank.NONE : staff;
    }

    public boolean hasQolComfort(UUID uuid) {
        return plugin.getCouronnesManager() != null && plugin.getCouronnesManager().hasQolSubscription(uuid);
    }

    public int prestigePoints(UUID uuid) {
        return plugin.getPrestigeManager() == null ? 0 : plugin.getPrestigeManager().getPlayerPoints(uuid);
    }

    public void grantPaid(UUID uuid, PlayerRank rank, int days) {
        if (uuid == null || !SubscriptionRules.isPaid(rank) || days <= 0) {
            return;
        }
        long now = now();
        long currentUntil = until(uuid, "sub_until");
        long base = Math.max(now, currentUntil);
        writeRank(uuid, "sub_rank", "sub_until", rank, base + days * 86_400L);
        syncDiscord(uuid);
    }

    public void grantRouletteRank(UUID uuid, PlayerRank rank, int days) {
        if (uuid == null || !SubscriptionRules.isPaid(rank) || days <= 0) {
            return;
        }
        long now = now();
        long currentUntil = until(uuid, "roulette_until");
        PlayerRank current = rouletteRank(uuid);
        PlayerRank next = SubscriptionRules.higher(current, rank);
        long base = Math.max(now, currentUntil);
        writeRank(uuid, "roulette_rank", "roulette_until", next, base + days * 86_400L);
        syncDiscord(uuid);
    }

    public void grantWeeklyCouronnes(Player player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        PlayerRank paid = paidRank(uuid);
        int amount = SubscriptionRules.weeklyCouronnes(paid);
        if (amount <= 0) {
            return;
        }
        String week = RouletteRules.weekId();
        if (week.equals(readString(uuid, "sub_week_claim"))) {
            return;
        }
        if (plugin.getCouronnesManager() != null && plugin.getCouronnesManager().deposit(uuid, amount)) {
            writeString(uuid, "sub_week_claim", week);
            player.sendMessage("§8[§6Couronnes§8] §7Abonnement : §d+" + amount + " Couronnes §7cette semaine.");
        }
    }

    public void deliverPendingRoulette(Player player) {
        if (player == null || plugin.getDatabaseManager() == null) {
            return;
        }
        String sql = "SELECT id, prize_id FROM shop_roulette_spins WHERE player_uuid = ? AND delivered = 0";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, player.getUniqueId().toString());
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                int id = rs.getInt("id");
                RouletteRules.Prize prize = RouletteRules.byId(rs.getString("prize_id"));
                if (prize != null && deliverPrize(player, prize)) {
                    markDelivered(id);
                    player.sendMessage("§8[§6Roulette§8] §7Lot reçu : §e" + prize.label());
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Roulette] livraison : " + e.getMessage());
        }
    }

    public void tickOnline() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            expireIfNeeded(player.getUniqueId());
            grantWeeklyCouronnes(player);
            deliverPendingRoulette(player);
            syncDiscord(player.getUniqueId());
        }
        migrateExpiredChests();
    }

    public void onJoin(Player player) {
        expireIfNeeded(player.getUniqueId());
        grantWeeklyCouronnes(player);
        deliverPendingRoulette(player);
        syncDiscord(player.getUniqueId());
        PlayerRank perk = perkRank(player.getUniqueId());
        if (SubscriptionRules.tier(perk) >= 2) {
            player.sendMessage("§8[§6Cantale§8] §7Bon retour, §e" + SubscriptionRules.chatLabel(perk) + "§7.");
        }
    }

    public int spinsAllowed(UUID uuid) {
        return RouletteRules.spinsFor(perkRank(uuid));
    }

    public int spinsUsed(UUID uuid) {
        String sql = "SELECT COUNT(*) FROM shop_roulette_spins WHERE player_uuid = ? AND week_id = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            stmt.setString(2, RouletteRules.weekId());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Roulette] compte : " + e.getMessage());
        }
        return 0;
    }

    private boolean deliverPrize(Player player, RouletteRules.Prize prize) {
        UUID uuid = player.getUniqueId();
        return switch (prize.kind()) {
            case "couronnes" -> plugin.getCouronnesManager() != null
                    && plugin.getCouronnesManager().deposit(uuid, prize.amount());
            case "tag" -> unlockTag(uuid, prize.id().equals("tag_braise") ? "tag-braise" : "titre-recrue");
            case "cosmetic" -> unlockCosmetic(uuid, prize.id().equals("mythic_cosmetic") ? "cape_royal" : "aura_ember");
            case "vote_key" -> giveVoteKey(player);
            case "rank" -> {
                grantRouletteRank(uuid, prize.id().startsWith("vip") ? PlayerRank.VIP : PlayerRank.AVENTURIER, prize.amount());
                yield true;
            }
            default -> false;
        };
    }

    private boolean unlockTag(UUID uuid, String tagId) {
        if (plugin.getTagManager() == null) {
            return false;
        }
        if (plugin.getTagManager().hasUnlockedTag(uuid, tagId)) {
            return plugin.getCouronnesManager() != null && plugin.getCouronnesManager().deposit(uuid, 10);
        }
        plugin.getTagManager().createCustomTag(tagId, tagId.equals("tag-braise") ? "Braise" : "Recrue");
        return plugin.getTagManager().unlockTag(uuid, tagId);
    }

    private boolean unlockCosmetic(UUID uuid, String cosmeticId) {
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (alreadyHasCosmetic(conn, uuid, cosmeticId)) {
                return plugin.getCouronnesManager() != null && plugin.getCouronnesManager().deposit(uuid, 25);
            }
            try (PreparedStatement ps = conn.prepareStatement("""
                    INSERT INTO player_cosmetics (uuid, cosmetic_id, kind, equipped, unlocked_at)
                    SELECT ?, ?, ?, 0, ?
                    WHERE NOT EXISTS (
                        SELECT 1 FROM player_cosmetics WHERE uuid = ? AND cosmetic_id = ?
                    )
                    """)) {
                String kind = cosmeticId.startsWith("cape") ? "CAPE" : "AURA";
                ps.setString(1, uuid.toString());
                ps.setString(2, cosmeticId);
                ps.setString(3, kind);
                ps.setLong(4, now());
                ps.setString(5, uuid.toString());
                ps.setString(6, cosmeticId);
                ps.executeUpdate();
            }
            return true;
        } catch (SQLException e) {
            plugin.getLogger().warning("[Roulette] cosmétique : " + e.getMessage());
            return false;
        }
    }

    private boolean alreadyHasCosmetic(Connection conn, UUID uuid, String cosmeticId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM player_cosmetics WHERE uuid = ? AND cosmetic_id = ?")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, cosmeticId);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        }
    }

    private boolean giveVoteKey(Player player) {
        if (plugin.getCrateManager() == null) {
            return false;
        }
        ItemStack key = plugin.getCrateManager().createCrateItem(CrateType.VOTE);
        player.getInventory().addItem(key).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        return true;
    }

    private void expireIfNeeded(UUID uuid) {
        if (until(uuid, "sub_until") > 0 && until(uuid, "sub_until") <= now()) {
            writeRank(uuid, "sub_rank", "sub_until", PlayerRank.NONE, until(uuid, "sub_until"));
        }
        if (until(uuid, "roulette_until") > 0 && until(uuid, "roulette_until") <= now()) {
            writeRank(uuid, "roulette_rank", "roulette_until", PlayerRank.NONE, until(uuid, "roulette_until"));
        }
    }

    private void migrateExpiredChests() {
        if (plugin.getPrivateChestService() == null) {
            return;
        }
        String sql = "SELECT uuid, sub_until, roulette_until FROM players WHERE (sub_until > 0 AND sub_until + ? < ?) OR (roulette_until > 0 AND roulette_until + ? < ?)";
        long grace = SubscriptionRules.GRACE_DAYS * 86_400L;
        long now = now();
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, grace);
            stmt.setLong(2, now);
            stmt.setLong(3, grace);
            stmt.setLong(4, now);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString("uuid"));
                plugin.getPrivateChestService().migrateOverflowChests(uuid);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Abonnement] migration PC : " + e.getMessage());
        }
    }

    private void syncDiscord(UUID uuid) {
        if (plugin.getDiscordBot() == null || !plugin.getDiscordBot().isConnected()) {
            return;
        }
        plugin.getDiscordBot().syncSubscriptionRoles(uuid, perkRank(uuid));
    }

    private PlayerRank activeRank(UUID uuid, String rankCol, String untilCol) {
        if (uuid == null) {
            return PlayerRank.NONE;
        }
        String sql = "SELECT " + rankCol + ", " + untilCol + " FROM players WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next() && rs.getLong(untilCol) > now()) {
                return PlayerRank.fromString(rs.getString(rankCol));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Abonnement] lecture : " + e.getMessage());
        }
        return PlayerRank.NONE;
    }

    private long until(UUID uuid, String column) {
        String sql = "SELECT " + column + " FROM players WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getLong(column);
            }
        } catch (SQLException ignored) {
        }
        return 0L;
    }

    private void writeRank(UUID uuid, String rankCol, String untilCol, PlayerRank rank, long until) {
        ensurePlayer(uuid);
        String sql = "UPDATE players SET " + rankCol + " = ?, " + untilCol + " = ? WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, rank == null ? "NONE" : rank.name());
            stmt.setLong(2, until);
            stmt.setString(3, uuid.toString());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Abonnement] écriture : " + e.getMessage());
        }
        if (plugin.getTagManager() != null) {
            plugin.getTagManager().invalidatePrefixCache(uuid);
        }
    }

    private String readString(UUID uuid, String column) {
        String sql = "SELECT " + column + " FROM players WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getString(column);
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    private void writeString(UUID uuid, String column, String value) {
        String sql = "UPDATE players SET " + column + " = ? WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, value);
            stmt.setString(2, uuid.toString());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Abonnement] claim : " + e.getMessage());
        }
    }

    private void markDelivered(int id) {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "UPDATE shop_roulette_spins SET delivered = 1 WHERE id = ?")) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Roulette] delivered : " + e.getMessage());
        }
    }

    private void ensurePlayer(UUID uuid) {
        PlayerDAO dao = new PlayerDAO(plugin);
        Player online = Bukkit.getPlayer(uuid);
        dao.createOrUpdatePlayer(uuid, online != null ? online.getName() : uuid.toString());
    }

    private static long now() {
        return System.currentTimeMillis() / 1000L;
    }
}
