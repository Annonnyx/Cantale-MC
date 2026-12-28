package fr.cantale.plugin.world;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.database.FactionBalanceRepository;
import fr.cantale.plugin.factions.Faction;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * KOTH S1 : uniquement pendant un event annoncé. Plus de farm permanente.
 */
public final class KothController {

    private final CantalePlugin plugin;
    private final Map<Integer, Integer> progress = new HashMap<>();
    private BukkitTask task;
    private BossBar bossBar;
    private volatile boolean eventActive;
    private final Map<Integer, Long> lastEventReward = new HashMap<>();

    public KothController(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 80L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        clearBar();
    }

    public void setEventActive(boolean active) {
        this.eventActive = active;
        progress.clear();
        lastEventReward.clear();
        if (!active) {
            clearBar();
        } else if (bossBar == null) {
            bossBar = Bukkit.createBossBar("§6KOTH d'event", BarColor.RED, BarStyle.SOLID);
        }
    }

    public boolean isEventActive() {
        return eventActive;
    }

    private void tick() {
        if (!eventActive) {
            return;
        }
        World world = Bukkit.getWorld(WorldTopology.WARZONE);
        if (world == null) {
            return;
        }
        Location center = world.getSpawnLocation();
        Map<Integer, Integer> present = new HashMap<>();
        for (Player player : world.getPlayers()) {
            if (plugin.getMinigameManager() != null
                    && !plugin.getMinigameManager().isParticipant(player.getUniqueId())) {
                continue;
            }
            Faction faction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
            if (faction == null) {
                continue;
            }
            Location at = player.getLocation();
            if (!KothRules.inside(at.getX() - center.getX(), at.getY() - center.getY(), at.getZ() - center.getZ())) {
                continue;
            }
            present.merge(faction.getId(), 1, Integer::sum);
            if (bossBar != null) {
                bossBar.addPlayer(player);
            }
        }
        Integer lead = KothRules.leading(present);
        boolean empty = present.isEmpty();
        boolean contested = !empty && lead == null;
        for (Integer factionId : present.keySet()) {
            progress.putIfAbsent(factionId, 0);
        }
        Iterator<Map.Entry<Integer, Integer>> it = progress.entrySet().iterator();
        int shown = 0;
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> entry = it.next();
            boolean leading = lead != null && lead.equals(entry.getKey());
            int next = KothRules.nextProgress(entry.getValue(), leading, contested, empty);
            if (next <= 0 && !present.containsKey(entry.getKey())) {
                it.remove();
                continue;
            }
            entry.setValue(next);
            if (leading) {
                shown = next;
            }
            if (leading && KothRules.captureComplete(next, true)) {
                resolveCapture(entry.getKey());
                progress.clear();
                return;
            }
        }
        if (bossBar != null) {
            if (contested) {
                bossBar.setTitle("§cKOTH contesté");
                bossBar.setProgress(0.5);
            } else if (lead != null) {
                Faction faction = plugin.getFactionManager().getFaction(lead);
                String name = faction == null ? "#" + lead : faction.getName();
                bossBar.setTitle("§6KOTH §e" + name + " §7" + shown + "/" + KothRules.EVENT_CAPTURE_SECONDS);
                bossBar.setProgress(Math.min(1.0, shown / (double) KothRules.EVENT_CAPTURE_SECONDS));
            } else {
                bossBar.setTitle("§6KOTH d'event");
                bossBar.setProgress(0);
            }
        }
    }

    private void resolveCapture(int factionId) {
        Faction faction = plugin.getFactionManager().getFaction(factionId);
        String name = faction == null ? ("#" + factionId) : faction.getName();
        long now = System.currentTimeMillis() / 1000L;
        Long last = lastEventReward.get(factionId);
        if (last != null && now < last + KothRules.EVENT_COOLDOWN_SECONDS) {
            plugin.messages().broadcast("koth.capped", name);
            return;
        }
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) {
                plugin.getLogger().warning("[KOTH] Récompense non versée : pool SQL indisponible.");
                plugin.messages().broadcast("koth.deferred", name);
                return;
            }
            boolean previous = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                if (!FactionBalanceRepository.applyDelta(conn, factionId, KothRules.EVENT_REWARD_CANTOX)) {
                    conn.rollback();
                    plugin.getLogger().warning("[KOTH] Crédit refusé pour le royaume " + factionId + ".");
                    return;
                }
                double updated = FactionBalanceRepository.readBalance(conn, factionId);
                conn.commit();
                if (faction != null) {
                    faction.setBalance(updated);
                }
                lastEventReward.put(factionId, now);
                if (plugin.getKingdomRankingManager() != null) {
                    plugin.getKingdomRankingManager().addEvents(factionId, KothRules.EVENT_POINTS);
                }
                plugin.messages().broadcast("koth.reward", name, (int) KothRules.EVENT_REWARD_CANTOX);
            } catch (SQLException e) {
                conn.rollback();
                plugin.getLogger().severe("[KOTH] Récompense échouée : " + e.getMessage());
            } finally {
                conn.setAutoCommit(previous);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("[KOTH] Récompense échouée : " + e.getMessage());
        }
    }

    private void clearBar() {
        if (bossBar != null) {
            bossBar.removeAll();
            bossBar = null;
        }
    }
}
