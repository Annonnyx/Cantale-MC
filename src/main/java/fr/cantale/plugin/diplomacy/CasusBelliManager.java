package fr.cantale.plugin.diplomacy;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.prestige.PrestigeRules;
import fr.cantale.plugin.util.ItemStackSerializer;
import fr.cantale.plugin.world.WorldRules;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Casus belli S1 : ouverture warzone, restitution, acceptation, expiration 24 h.
 */
public final class CasusBelliManager {

    public record Casus(
            int id,
            int victimFactionId,
            int aggressorFactionId,
            UUID killerUuid,
            UUID victimUuid,
            String reason,
            long openedAt,
            long expiresAt,
            String status,
            String lootBase64
    ) {
    }

    private final CantalePlugin plugin;

    public CasusBelliManager(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public static String createSql(boolean sqlite) {
        String id = sqlite ? "INTEGER PRIMARY KEY AUTOINCREMENT" : "INTEGER PRIMARY KEY AUTO_INCREMENT";
        return """
                CREATE TABLE IF NOT EXISTS casus_belli (
                    id %s,
                    victim_faction_id INTEGER NOT NULL,
                    aggressor_faction_id INTEGER NOT NULL,
                    killer_uuid VARCHAR(36) NOT NULL,
                    victim_uuid VARCHAR(36) NOT NULL,
                    reason VARCHAR(64) NOT NULL,
                    opened_at BIGINT NOT NULL,
                    expires_at BIGINT NOT NULL,
                    status VARCHAR(24) NOT NULL,
                    loot_base64 TEXT
                )
                """.formatted(id);
    }

    public static String createKillsSql(boolean sqlite) {
        String id = sqlite ? "INTEGER PRIMARY KEY AUTOINCREMENT" : "INTEGER PRIMARY KEY AUTO_INCREMENT";
        return """
                CREATE TABLE IF NOT EXISTS casus_warzone_kills (
                    id %s,
                    killer_faction_id INTEGER NOT NULL,
                    victim_faction_id INTEGER NOT NULL,
                    killer_uuid VARCHAR(36) NOT NULL,
                    victim_uuid VARCHAR(36) NOT NULL,
                    killed_at BIGINT NOT NULL
                )
                """.formatted(id);
    }

    public void onWarzoneKill(Player victim, Player killer) {
        if (victim == null || killer == null) {
            return;
        }
        if (!WorldRules.isWarzone(victim.getWorld().getName())) {
            return;
        }
        if (plugin.getCombattantManager() != null
                && plugin.getCombattantManager().isCombattant(victim.getUniqueId())) {
            return;
        }
        Faction victimFac = plugin.getFactionManager().getPlayerFaction(victim.getUniqueId());
        Faction killerFac = plugin.getFactionManager().getPlayerFaction(killer.getUniqueId());
        if (victimFac == null || killerFac == null || victimFac.getId() == killerFac.getId()) {
            return;
        }
        if (plugin.getDiplomatieManager() != null
                && plugin.getDiplomatieManager().isAtWar(victimFac.getId(), killerFac.getId())) {
            return;
        }

        long now = System.currentTimeMillis();
        recordKill(killerFac.getId(), victimFac.getId(), killer.getUniqueId(), victim.getUniqueId(), now);

        boolean killerNew = isNewcomer(killer);
        boolean victimNew = isNewcomer(victim);
        if (CasusBelliRules.opensFromNewcomerKill(!killerNew, victimNew, true, true, false)) {
            open(victimFac, killerFac, killer.getUniqueId(), victim.getUniqueId(), "nouveau", now);
            return;
        }
        int recent = countKills(killerFac.getId(), victimFac.getId(), now - CasusBelliRules.KILL_WINDOW_MS);
        if (CasusBelliRules.opensFromKillCount(recent)) {
            open(victimFac, killerFac, killer.getUniqueId(), victim.getUniqueId(), "cinq-kills", now);
        }
    }

    public void rememberLoot(Player victim, Player killer, List<ItemStack> loot) {
        if (victim == null || killer == null || loot == null || loot.isEmpty()) {
            return;
        }
        Faction victimFac = plugin.getFactionManager().getPlayerFaction(victim.getUniqueId());
        Faction killerFac = plugin.getFactionManager().getPlayerFaction(killer.getUniqueId());
        if (victimFac == null || killerFac == null) {
            return;
        }
        Casus open = findOpen(victimFac.getId(), killerFac.getId());
        if (open == null) {
            return;
        }
        String encoded = ItemStackSerializer.toBase64(loot.toArray(ItemStack[]::new));
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "UPDATE casus_belli SET loot_base64 = ? WHERE id = ?")) {
            stmt.setString(1, encoded);
            stmt.setInt(2, open.id());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Casus] loot : " + e.getMessage());
        }
    }

    public String restitute(Faction victimFac, Player actor) {
        Casus open = findOpenForVictim(victimFac.getId());
        if (open == null) {
            return "Aucun casus belli ouvert.";
        }
        return doRestitute(open, actor);
    }

    public String offerRestitute(Faction aggressor, Player actor) {
        Casus open = findOpenForAggressor(aggressor.getId());
        if (open == null) {
            return "Aucun casus belli ouvert contre votre royaume.";
        }
        return doRestitute(open, actor);
    }

    public String accept(Faction victimFac) {
        Casus open = findOpenForVictim(victimFac.getId());
        if (open == null) {
            return "Aucun casus belli ouvert.";
        }
        Faction aggressor = plugin.getFactionManager().getFaction(open.aggressorFactionId());
        if (aggressor == null) {
            return "Royaume agresseur introuvable.";
        }
        if (plugin.getDiplomatieManager() == null
                || !plugin.getDiplomatieManager().startWarForced(victimFac.getId(), aggressor.getId())) {
            return "Impossible de démarrer la guerre.";
        }
        setStatus(open.id(), "accepted");
        Bukkit.broadcastMessage("§4[Casus belli] §e" + victimFac.getName()
                + " §caccepte la guerre contre §e" + aggressor.getName() + "§c.");
        sendDiscord("Casus belli accepté",
                victimFac.getName() + " accepte la guerre contre " + aggressor.getName() + ".");
        return null;
    }

    public List<Casus> listOpenPublic() {
        expireIfNeeded();
        return List.copyOf(listOpen());
    }

    /** Arbitrage staff : le casus contesté force la guerre. */
    public String staffApprove(int casusId, String staff) {
        Casus casus = findById(casusId);
        if (casus == null || !"open".equals(casus.status())) {
            return "Casus belli introuvable ou déjà clos.";
        }
        Faction victimFac = plugin.getFactionManager().getFaction(casus.victimFactionId());
        Faction aggressor = plugin.getFactionManager().getFaction(casus.aggressorFactionId());
        if (victimFac == null || aggressor == null) {
            return "Royaume introuvable.";
        }
        if (plugin.getDiplomatieManager() == null
                || !plugin.getDiplomatieManager().startWarForced(victimFac.getId(), aggressor.getId())) {
            return "Impossible de démarrer la guerre.";
        }
        setStatus(casusId, "accepted");
        plugin.getLogger().info("[Casus] " + staff + " a approuvé le casus #" + casusId);
        Bukkit.broadcastMessage("§4[Casus belli] §7Staff : guerre forcée entre §e"
                + victimFac.getName() + " §7et §e" + aggressor.getName() + "§7.");
        sendDiscord("Casus belli arbitré",
                "Le staff a forcé la guerre entre " + victimFac.getName() + " et " + aggressor.getName() + ".");
        return null;
    }

    public String staffCancel(int casusId, String staff) {
        Casus casus = findById(casusId);
        if (casus == null || !"open".equals(casus.status())) {
            return "Casus belli introuvable ou déjà clos.";
        }
        setStatus(casusId, "cancelled");
        plugin.getLogger().info("[Casus] " + staff + " a annulé le casus #" + casusId);
        Bukkit.broadcastMessage("§8[§6Cantale§8] §7Casus belli #" + casusId + " annulé par le staff.");
        sendDiscord("Casus belli annulé", "Le staff a annulé le casus #" + casusId + ".");
        return null;
    }

    public void tickExpire() {
        long now = System.currentTimeMillis();
        for (Casus casus : listOpen()) {
            if (casus.expiresAt() <= now) {
                setStatus(casus.id(), "expired");
                Faction victim = plugin.getFactionManager().getFaction(casus.victimFactionId());
                Faction aggressor = plugin.getFactionManager().getFaction(casus.aggressorFactionId());
                String v = victim != null ? victim.getName() : "#" + casus.victimFactionId();
                String a = aggressor != null ? aggressor.getName() : "#" + casus.aggressorFactionId();
                Bukkit.broadcastMessage("§8[§6Cantale§8] §7Casus belli expiré : §e" + v + " §7contre §e" + a + "§7.");
                sendDiscord("Casus belli expiré", v + " n'a pas répondu contre " + a + ".");
            }
        }
    }

    public Casus findOpenForVictim(int victimFactionId) {
        expireIfNeeded();
        for (Casus casus : listOpen()) {
            if (casus.victimFactionId() == victimFactionId) {
                return casus;
            }
        }
        return null;
    }

    private String doRestitute(Casus open, Player actor) {
        Player victim = Bukkit.getPlayer(open.victimUuid());
        Player killer = Bukkit.getPlayer(open.killerUuid());
        ItemStack[] loot = ItemStackSerializer.fromBase64(open.lootBase64());
        if (loot != null) {
            for (ItemStack stack : loot) {
                if (stack == null || stack.getType().isAir()) {
                    continue;
                }
                if (killer != null && killer.isOnline()) {
                    killer.getInventory().removeItem(stack.clone());
                }
                if (victim != null && victim.isOnline()) {
                    victim.getInventory().addItem(stack.clone()).values()
                            .forEach(left -> victim.getWorld().dropItemNaturally(victim.getLocation(), left));
                } else if (plugin.getPrivateChestService() != null) {
                    plugin.getPrivateChestService().storeItemsInPrivateChest(
                            open.victimUuid(), List.of(stack.clone()));
                }
            }
        }
        setStatus(open.id(), "restituted");
        Faction victimFac = plugin.getFactionManager().getFaction(open.victimFactionId());
        Faction aggressor = plugin.getFactionManager().getFaction(open.aggressorFactionId());
        String v = victimFac != null ? victimFac.getName() : "victime";
        String a = aggressor != null ? aggressor.getName() : "agresseur";
        Bukkit.broadcastMessage("§a[Casus belli] §e" + a + " §arestitue le stuff à §e" + v + "§a. Casus annulé.");
        sendDiscord("Restitution", a + " restitue le stuff à " + v + ".");
        if (actor != null) {
            actor.sendMessage("§8[§6Cantale§8] §aRestitution enregistrée.");
        }
        return null;
    }

    private void open(Faction victim, Faction aggressor, UUID killer, UUID victimPlayer, String reason, long now) {
        if (findOpen(victim.getId(), aggressor.getId()) != null) {
            return;
        }
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO casus_belli (victim_faction_id, aggressor_faction_id, killer_uuid, victim_uuid, reason, opened_at, expires_at, status, loot_base64) VALUES (?,?,?,?,?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, victim.getId());
            stmt.setInt(2, aggressor.getId());
            stmt.setString(3, killer.toString());
            stmt.setString(4, victimPlayer.toString());
            stmt.setString(5, reason);
            stmt.setLong(6, now);
            stmt.setLong(7, now + CasusBelliRules.RESPONSE_MS);
            stmt.setString(8, "open");
            stmt.setString(9, "");
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Casus] open : " + e.getMessage());
            return;
        }
        Bukkit.broadcastMessage("§4[Casus belli] §e" + victim.getName()
                + " §cpeut répondre à §e" + aggressor.getName()
                + " §cpendant 24 h : §7/r war restitute §cou §7/r war accept-casus§c.");
        notifyFaction(victim, "§cCasus belli ouvert. §7/r war restitute §cou §7/r war accept-casus§c.");
        notifyFaction(aggressor, "§eCasus belli ouvert contre vous. §7/r war restitute §epour rendre le stuff.");
        sendDiscord("Casus belli ouvert",
                victim.getName() + " contre " + aggressor.getName() + " (" + reason + ").");
    }

    private boolean isNewcomer(Player player) {
        long created = plugin.getPlayerDAO() != null ? plugin.getPlayerDAO().getCreatedAt(player.getUniqueId()) : 0L;
        int points = plugin.getPrestigeManager() != null
                ? plugin.getPrestigeManager().getPlayerPoints(player.getUniqueId()) : 0;
        return CasusBelliRules.isNewcomer(created, PrestigeRules.playerTier(points), System.currentTimeMillis());
    }

    private void recordKill(int killerFac, int victimFac, UUID killer, UUID victim, long now) {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO casus_warzone_kills (killer_faction_id, victim_faction_id, killer_uuid, victim_uuid, killed_at) VALUES (?,?,?,?,?)")) {
            stmt.setInt(1, killerFac);
            stmt.setInt(2, victimFac);
            stmt.setString(3, killer.toString());
            stmt.setString(4, victim.toString());
            stmt.setLong(5, now);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Casus] kill : " + e.getMessage());
        }
    }

    private int countKills(int killerFac, int victimFac, long since) {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT COUNT(*) FROM casus_warzone_kills WHERE killer_faction_id = ? AND victim_faction_id = ? AND killed_at >= ?")) {
            stmt.setInt(1, killerFac);
            stmt.setInt(2, victimFac);
            stmt.setLong(3, since);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Casus] count : " + e.getMessage());
        }
        return 0;
    }

    private Casus findOpen(int victimFac, int aggressorFac) {
        expireIfNeeded();
        for (Casus casus : listOpen()) {
            if (casus.victimFactionId() == victimFac && casus.aggressorFactionId() == aggressorFac) {
                return casus;
            }
        }
        return null;
    }

    private Casus findOpenForAggressor(int aggressorFac) {
        expireIfNeeded();
        for (Casus casus : listOpen()) {
            if (casus.aggressorFactionId() == aggressorFac) {
                return casus;
            }
        }
        return null;
    }

    private Casus findById(int id) {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM casus_belli WHERE id = ?")) {
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return read(rs);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Casus] find : " + e.getMessage());
        }
        return null;
    }

    private List<Casus> listOpen() {
        List<Casus> out = new ArrayList<>();
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM casus_belli WHERE status = 'open'");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                out.add(read(rs));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Casus] list : " + e.getMessage());
        }
        return out;
    }

    private void expireIfNeeded() {
        tickExpire();
    }

    private void setStatus(int id, String status) {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement("UPDATE casus_belli SET status = ? WHERE id = ?")) {
            stmt.setString(1, status);
            stmt.setInt(2, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Casus] status : " + e.getMessage());
        }
    }

    private static Casus read(ResultSet rs) throws SQLException {
        return new Casus(
                rs.getInt("id"),
                rs.getInt("victim_faction_id"),
                rs.getInt("aggressor_faction_id"),
                UUID.fromString(rs.getString("killer_uuid")),
                UUID.fromString(rs.getString("victim_uuid")),
                rs.getString("reason"),
                rs.getLong("opened_at"),
                rs.getLong("expires_at"),
                rs.getString("status"),
                rs.getString("loot_base64"));
    }

    private void notifyFaction(Faction faction, String message) {
        for (UUID member : faction.getMembers()) {
            Player player = Bukkit.getPlayer(member);
            if (player != null) {
                player.sendMessage(message);
            }
        }
    }

    private void sendDiscord(String title, String desc) {
        if (plugin.getDiscordBot() != null && plugin.getDiscordBot().isConnected()) {
            long channelId = plugin.getDiscordBot().getConfig().getMcFactionsChannelId();
            if (channelId != 0L) {
                plugin.getDiscordBot().sendEmbedToChannel(channelId, java.awt.Color.RED, title, desc);
            }
        }
    }
}
