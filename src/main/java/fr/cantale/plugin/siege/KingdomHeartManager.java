package fr.cantale.plugin.siege;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Claim;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.skills.Skill;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cœur de royaume : 200 PV + architectes, brèche 15 min, repose 50 000 après 30 min.
 */
public final class KingdomHeartManager {

    public static final int BASE_HP = 200;
    public static final long BREACH_MS = 15L * 60L * 1000L;
    public static final long REPLACE_DELAY_MS = 30L * 60L * 1000L;
    public static final int REPLACE_COST = 50_000;

    public record Heart(int factionId, String world, int x, int y, int z, int hp, int maxHp,
                        long destroyedAt, long breachUntil) {
        boolean withinReach(String dimension, int originX, int originY, int originZ) {
            return destroyedAt <= 0 && world.equals(dimension) && Math.abs(x - originX) <= 4
                    && Math.abs(y - originY) <= 4 && Math.abs(z - originZ) <= 4;
        }
    }

    private final CantalePlugin plugin;
    private final Map<Integer, Heart> byFaction = new ConcurrentHashMap<>();

    public KingdomHeartManager(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public static String createSql() {
        return """
                CREATE TABLE IF NOT EXISTS kingdom_hearts (
                    faction_id INTEGER PRIMARY KEY,
                    world VARCHAR(255) NOT NULL,
                    x INTEGER NOT NULL,
                    y INTEGER NOT NULL,
                    z INTEGER NOT NULL,
                    hp INTEGER NOT NULL,
                    max_hp INTEGER NOT NULL,
                    destroyed_at BIGINT NOT NULL,
                    breach_until BIGINT NOT NULL
                )
                """;
    }

    public void load() {
        byFaction.clear();
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM kingdom_hearts");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Heart heart = read(rs);
                byFaction.put(heart.factionId(), heart);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Cœur] load : " + e.getMessage());
        }
    }

    public Heart get(int factionId) {
        return byFaction.get(factionId);
    }

    public Heart getAt(Block block) {
        if (block == null) {
            return null;
        }
        for (Heart heart : byFaction.values()) {
            if (heart.destroyedAt() > 0) {
                continue;
            }
            if (heart.world().equals(block.getWorld().getName())
                    && heart.x() == block.getX()
                    && heart.y() == block.getY()
                    && heart.z() == block.getZ()) {
                return heart;
            }
        }
        return null;
    }

    public boolean isHeartBlock(Block block) {
        return getAt(block) != null;
    }

    public String place(Player player, Block block) {
        Faction faction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (faction == null) {
            return "Vous devez être dans un royaume.";
        }
        Claim claim = plugin.getFactionManager().getClaimAt(
                block.getWorld().getName(), block.getChunk().getX(), block.getChunk().getZ());
        if (claim == null || claim.getFactionId() != faction.getId()) {
            return "Le Cœur se pose dans un claim de votre royaume.";
        }
        Heart existing = byFaction.get(faction.getId());
        long now = System.currentTimeMillis();
        if (existing != null && existing.destroyedAt() <= 0) {
            return "Votre royaume a déjà un Cœur actif.";
        }
        if (existing != null && existing.destroyedAt() > 0
                && now < existing.destroyedAt() + REPLACE_DELAY_MS) {
            return "Le Cœur se repose 30 min après sa destruction.";
        }
        if (existing != null && existing.destroyedAt() > 0) {
            if (plugin.getBankManager() == null
                    || !debitBank(faction, REPLACE_COST, player.getUniqueId(), "Repose du Cœur")) {
                return "Banque insuffisante : 50 000 Cantox pour reposer le Cœur.";
            }
        }
        int architects = plugin.getSkillService() != null
                ? plugin.getSkillService().count(faction, Skill.ARCHITECTE) : 0;
        int maxHp = BASE_HP + Math.min(5, architects) * 20;
        block.setType(Material.LODESTONE);
        Heart heart = new Heart(faction.getId(), block.getWorld().getName(),
                block.getX(), block.getY(), block.getZ(), maxHp, maxHp, 0L, 0L);
        byFaction.put(faction.getId(), heart);
        save(heart);
        return null;
    }

    public void damage(Heart heart, int amount, Player attacker) {
        if (heart == null || heart.destroyedAt() > 0 || amount <= 0) {
            return;
        }
        int hp = Math.max(0, heart.hp() - amount);
        if (hp > 0) {
            Heart next = new Heart(heart.factionId(), heart.world(), heart.x(), heart.y(), heart.z(),
                    hp, heart.maxHp(), 0L, 0L);
            byFaction.put(heart.factionId(), next);
            save(next);
            if (attacker != null) {
                attacker.sendMessage("§8[§6Cœur§8] §7PV restants : §c" + hp + "§7/§c" + heart.maxHp());
            }
            return;
        }
        destroy(heart, attacker);
    }

    public boolean isBreached(Claim claim) {
        if (claim == null) {
            return false;
        }
        Heart heart = byFaction.get(claim.getFactionId());
        if (heart == null || heart.breachUntil() <= System.currentTimeMillis()) {
            return false;
        }
        if (heart.world().equals(claimWorld(claim))
                && Math.abs(heartChunkX(heart) - claim.getChunkX()) <= 1
                && Math.abs(heartChunkZ(heart) - claim.getChunkZ()) <= 1) {
            return true;
        }
        return adjacentToHeartClaim(claim, heart);
    }

    public boolean canAttackerLoot(Player player, Claim claim) {
        if (player == null || claim == null || !isBreached(claim)) {
            return false;
        }
        Faction attacker = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (attacker == null || plugin.getDiplomatieManager() == null) {
            return false;
        }
        return plugin.getDiplomatieManager().isAtWar(attacker.getId(), claim.getFactionId())
                && WarWindow.isOpen();
    }

    private void destroy(Heart heart, Player attacker) {
        long now = System.currentTimeMillis();
        Heart next = new Heart(heart.factionId(), heart.world(), heart.x(), heart.y(), heart.z(),
                0, heart.maxHp(), now, now + BREACH_MS);
        byFaction.put(heart.factionId(), next);
        save(next);
        World world = Bukkit.getWorld(heart.world());
        if (world != null) {
            world.getBlockAt(heart.x(), heart.y(), heart.z()).setType(Material.AIR);
        }
        Faction defender = plugin.getFactionManager().getFaction(heart.factionId());
        String name = defender != null ? defender.getName() : "#" + heart.factionId();
        String alert="§4[Siège] §cLe Cœur de §e"+name+" §cest tombé. Brèche 15 min.";
        var attacking=attacker==null?null:plugin.getFactionManager().getPlayerFaction(attacker.getUniqueId());
        var bridge=plugin.getClientMapBridge();
        for(Player viewer:Bukkit.getOnlinePlayers()){
            boolean urgent=defender!=null && defender.isMember(viewer.getUniqueId())
                    || attacking!=null && attacking.isMember(viewer.getUniqueId());
            if(bridge==null || !(urgent?bridge.notice(viewer,alert,true):bridge.eventNotice(viewer,alert)))
                viewer.sendMessage(alert);
        }
        if (attacker != null && plugin.getKingdomRankingManager() != null) {
            Faction atk = plugin.getFactionManager().getPlayerFaction(attacker.getUniqueId());
            if (atk != null) {
                plugin.getKingdomRankingManager().addPvp(atk.getId(), 50);
            }
        }
    }

    private boolean adjacentToHeartClaim(Claim claim, Heart heart) {
        int hx = heartChunkX(heart);
        int hz = heartChunkZ(heart);
        return heart.world().equals(claimWorld(claim))
                && Math.abs(hx - claim.getChunkX()) <= 1
                && Math.abs(hz - claim.getChunkZ()) <= 1;
    }

    private static int heartChunkX(Heart heart) {
        return heart.x() >> 4;
    }

    private static int heartChunkZ(Heart heart) {
        return heart.z() >> 4;
    }

    private static String claimWorld(Claim claim) {
        return claim.getWorld();
    }

    private boolean debitBank(Faction faction, int amount, UUID actor, String reason) {
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null || !fr.cantale.plugin.database.FactionBalanceRepository.applyDelta(
                    conn, faction.getId(), -amount)) {
                return false;
            }
            double after = fr.cantale.plugin.database.FactionBalanceRepository.readBalance(conn, faction.getId());
            faction.setBalance(after);
            if (plugin.getBankManager() != null) {
                plugin.getBankManager().logTransaction(faction.getId(), actor, "HEART_REPLACE", amount, after, reason);
            }
            return true;
        } catch (SQLException e) {
            plugin.getLogger().warning("[Cœur] débit : " + e.getMessage());
            return false;
        }
    }

    private void save(Heart heart) {
        String sql = plugin.getDatabaseManager().isSQLite()
                ? """
                INSERT INTO kingdom_hearts (faction_id, world, x, y, z, hp, max_hp, destroyed_at, breach_until)
                VALUES (?,?,?,?,?,?,?,?,?)
                ON CONFLICT(faction_id) DO UPDATE SET
                    world=excluded.world, x=excluded.x, y=excluded.y, z=excluded.z,
                    hp=excluded.hp, max_hp=excluded.max_hp, destroyed_at=excluded.destroyed_at,
                    breach_until=excluded.breach_until
                """
                : """
                INSERT INTO kingdom_hearts (faction_id, world, x, y, z, hp, max_hp, destroyed_at, breach_until)
                VALUES (?,?,?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE
                    world=VALUES(world), x=VALUES(x), y=VALUES(y), z=VALUES(z),
                    hp=VALUES(hp), max_hp=VALUES(max_hp), destroyed_at=VALUES(destroyed_at),
                    breach_until=VALUES(breach_until)
                """;
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, heart.factionId());
            stmt.setString(2, heart.world());
            stmt.setInt(3, heart.x());
            stmt.setInt(4, heart.y());
            stmt.setInt(5, heart.z());
            stmt.setInt(6, heart.hp());
            stmt.setInt(7, heart.maxHp());
            stmt.setLong(8, heart.destroyedAt());
            stmt.setLong(9, heart.breachUntil());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Cœur] save : " + e.getMessage());
        }
    }

    private static Heart read(ResultSet rs) throws SQLException {
        return new Heart(
                rs.getInt("faction_id"),
                rs.getString("world"),
                rs.getInt("x"),
                rs.getInt("y"),
                rs.getInt("z"),
                rs.getInt("hp"),
                rs.getInt("max_hp"),
                rs.getLong("destroyed_at"),
                rs.getLong("breach_until"));
    }

    public Location location(Heart heart) {
        World world = Bukkit.getWorld(heart.world());
        if (world == null) {
            return null;
        }
        return new Location(world, heart.x(), heart.y(), heart.z());
    }
}
