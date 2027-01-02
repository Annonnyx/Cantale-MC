package fr.cantale.plugin.rank;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.boutique.RouletteRules;
import fr.cantale.plugin.crate.CrateType;
import fr.cantale.plugin.database.PlayerDAO;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import fr.cantale.plugin.boutique.RouletteDelivery;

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
        try(var c=plugin.getDatabaseManager().getConnection();
            var ps=c.prepareStatement("UPDATE players SET sub_week_claim=?,couronnes=couronnes+? WHERE uuid=? AND (sub_week_claim IS NULL OR sub_week_claim<>?)")){
            ps.setString(1,week);
            ps.setInt(2,amount);
            ps.setString(3,uuid.toString());
            ps.setString(4,week);
            if(ps.executeUpdate()==1)player.sendMessage("§6Abonnement · §d+"+amount+" Couronnes cette semaine.");
        }catch(SQLException ex){
            plugin.getLogger().warning("[Abonnement] Prime différée · "+ex.getMessage());
        }
    }

    public void deliverPendingRoulette(Player player) {
        if(player==null || !player.isOnline() || plugin.getDatabaseManager()==null)return;
        var id=player.getUniqueId();
        var db=plugin.getDatabaseManager();
        var pending=new java.util.LinkedHashMap<Integer,RouletteRules.Prize>();
        try {
            try(var c=db.getConnection();
                var ps=c.prepareStatement("SELECT id,prize_id FROM shop_roulette_spins WHERE player_uuid=? AND delivered=0 ORDER BY id")){
                ps.setString(1,id.toString());
                try(var rows=ps.executeQuery()){
                    while(rows.next())pending.put(rows.getInt(1),RouletteRules.byId(rows.getString(2)));
                }
            }
            for(var entry:pending.entrySet()){
                var prize=entry.getValue();
                if(prize==null)continue;
                byte[] key=prize.kind().equals("vote_key")?plugin.getCrateManager().createCrateItem(CrateType.VOTE).serializeAsBytes():null;
                try(var conn=db.getConnection()){
                    if(!RouletteDelivery.settle(conn,db.isSQLite(),id,entry.getKey(),prize,key,now()))continue;
                }
                if(key!=null)new fr.cantale.plugin.crate.RewardReserve(plugin).deliverPending(player);
                if(prize.kind().equals("rank")){
                    if(plugin.getTagManager()!=null)plugin.getTagManager().invalidatePrefixCache(id);
                    syncDiscord(id);
                }
                String msg="Roulette · "+prize.label();
                if(plugin.getClientMapBridge()==null || !plugin.getClientMapBridge().notice(player,msg,false))
                    player.sendMessage("§6"+msg);
            }
        } catch(SQLException ex){
            plugin.getLogger().warning("[Roulette] Livraison différée · "+ex.getMessage());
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

    private void ensurePlayer(UUID uuid) {
        PlayerDAO dao = new PlayerDAO(plugin);
        Player online = Bukkit.getPlayer(uuid);
        dao.createOrUpdatePlayer(uuid, online != null ? online.getName() : uuid.toString());
    }

    private static long now() {
        return System.currentTimeMillis() / 1000L;
    }
}
