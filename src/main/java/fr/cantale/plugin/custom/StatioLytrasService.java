package fr.cantale.plugin.custom;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import org.bukkit.boss.BossBar;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;

/**
 * Statio-Lytras : consommable, vol 15 min dans les claims du royaume. Le temps s'ajoute.
 */
public final class StatioLytrasService implements Listener {

    public static final int DURATION_SECONDS = 15 * 60;

    private final CantalePlugin plugin;
    private final CustomItemManager items = new CustomItemManager();
    private BukkitTask task;
    // Le compte à rebours ne fait aucune requête SQL par tick.
    private final Map<UUID, Long> expires = new HashMap<>();
    private final Map<UUID, BossBar> bars = new HashMap<>();
    private final Map<UUID, Integer> initialSeconds = new HashMap<>();
    private final java.util.Set<UUID> enabled = new java.util.HashSet<>();

    public StatioLytrasService(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        for (Player p : Bukkit.getOnlinePlayers()) load(p);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        for (Player p : Bukkit.getOnlinePlayers()) forget(p);
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public boolean isActive(UUID uuid) {
        return remainingSeconds(uuid) > 0;
    }

    public int remainingSeconds(UUID uuid) {
        return (int) Math.max(0L, expires.getOrDefault(uuid, 0L) - System.currentTimeMillis() / 1000L);
    }

    public static String clock(int seconds) {
        return "%02d:%02d".formatted(Math.max(0, seconds) / 60, Math.max(0, seconds) % 60);
    }

    public boolean nativeFlight(Player p) {
        return p.getGameMode() == org.bukkit.GameMode.CREATIVE || p.getGameMode() == org.bukkit.GameMode.SPECTATOR;
    }

    public boolean permitted(Player p, org.bukkit.Location to) {
        return !inCombat(p) && plugin.getFlyCommand().inOwnClaim(p, to)
                && (plugin.getCombattantManager() == null || !plugin.getCombattantManager().isCombattant(p.getUniqueId()))
                && (plugin.getMinigameManager() == null || !plugin.getMinigameManager().isInEvent(p.getUniqueId()));
    }

    public boolean activate(Player player) {
        if (player == null) return false;
        if (nativeFlight(player)) {
            player.sendMessage("§ePasse en survie pour utiliser la Statio-Lytras. Objet conservé.");
            return false;
        }
        if (!permitted(player, player.getLocation())) {
            player.sendMessage("§cStatio-Lytras utilisable dans tes claims, hors combat et hors événement. Objet conservé.");
            return false;
        }
        long now = System.currentTimeMillis() / 1000L;
        UUID id = player.getUniqueId();
        // Une seule mise à jour additionne le crédit existant sans l’écraser sur une panne de lecture.
        try (var db = plugin.getDatabaseManager().getConnection()) {
            if (db == null) throw new SQLException("Base indisponible");
            db.setAutoCommit(false);
            try (var stmt = db.prepareStatement("""
                    UPDATE players SET statio_until=(CASE WHEN statio_until > ? THEN statio_until ELSE ? END)+?
                    WHERE uuid=?
                    """)) {
                stmt.setLong(1, now);
                stmt.setLong(2, now);
                stmt.setInt(3, DURATION_SECONDS);
                stmt.setString(4, id.toString());
                if (stmt.executeUpdate() != 1) throw new SQLException("Profil introuvable");
                long until = readUntil(db, id);
                db.commit();
                expires.put(id, until);
            } catch (SQLException e) {
                db.rollback();
                throw e;
            } finally { db.setAutoCommit(true); }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Statio] " + e.getMessage());
            player.sendMessage("§cCrédit de vol indisponible. Objet conservé.");
            return false;
        }
        enable(player, true);
        return true;
    }

    public void showTime(Player player) {
        int left = remainingSeconds(player.getUniqueId());
        player.sendMessage(left > 0 ? "§6Statio-Lytras · §e" + clock(left) + " §7restantes, même hors claim"
                : "§7Aucun temps de Statio-Lytras en cours.");
    }

    public void enable(Player player, boolean timed) {
        enabled.add(player.getUniqueId());
        player.setAllowFlight(true);
        player.setFlying(true);
        if (timed) {
            initialSeconds.put(player.getUniqueId(), Math.max(1, remainingSeconds(player.getUniqueId())));
            updateBar(player);
            showTime(player);
        } else player.sendMessage("§aVol dans tes claims activé · sans limite de temps.");
    }

    public void disable(Player player) {
        UUID id = player.getUniqueId();
        boolean managed = enabled.remove(id);
        initialSeconds.remove(id);
        var bar = bars.remove(id);
        if (bar != null) bar.removeAll();
        if (nativeFlight(player) || (!managed && !isActive(id))) return;
        player.setFlying(false);
        player.setAllowFlight(false);
    }

    public void enforce(Player p, org.bukkit.Location to) {
        UUID id = p.getUniqueId();
        if (nativeFlight(p) || (!enabled.contains(id) && !isActive(id))) return;
        if ((p.getAllowFlight() || p.isFlying()) && !permitted(p, to)) {
            disable(p);
            p.sendMessage("§cVol coupé. Reviens dans tes claims hors combat puis utilise /fly.");
        }
    }

    public void forget(Player p) {
        disable(p);
        expires.remove(p.getUniqueId());
    }

    private void updateBar(Player p) {
        int seconds = remainingSeconds(p.getUniqueId());
        var bar = bars.computeIfAbsent(p.getUniqueId(), id -> {
            var created = Bukkit.createBossBar("Statio-Lytras", BarColor.YELLOW, BarStyle.SOLID);
            created.addPlayer(p);
            return created;
        });
        bar.setTitle("§6Statio-Lytras §8· §f" + clock(seconds) + " §7de vol restant");
        bar.setColor(seconds <= 60 ? BarColor.RED : BarColor.YELLOW);
        bar.setProgress(Math.min(1.0, seconds / (double) initialSeconds.getOrDefault(p.getUniqueId(), DURATION_SECONDS)));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) { load(event.getPlayer()); }

    private void load(Player player) {
        UUID id = player.getUniqueId();
        try (var db = plugin.getDatabaseManager().getConnection()) {
            if (db != null) {
                long until = readUntil(db, id);
                if (until > System.currentTimeMillis() / 1000L) expires.put(id, until);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Statio] lecture " + e.getMessage());
        }
        if (!nativeFlight(player)) {
            player.setFlying(false);
            player.setAllowFlight(false);
        }
        if (isActive(id)) player.sendMessage("§6Statio-Lytras · §e" + clock(remainingSeconds(id)) + " §7· /fly dans ton claim");
    }

    @EventHandler
    public void onGlide(EntityToggleGlideEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        ItemStack chest = player.getInventory().getChestplate();
        if (chest != null && items.getCustomItemType(chest) == CustomItemType.STATIO_LYTRAS) {
            event.setCancelled(true);
            player.setGliding(false);
        }
    }

    @EventHandler
    public void onInventory(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        if (isStatio(current) || isStatio(cursor)) {
            if (event.getSlotType() == org.bukkit.event.inventory.InventoryType.SlotType.ARMOR) {
                event.setCancelled(true);
            }
        }
    }

    private void tick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            if (expires.containsKey(id) && remainingSeconds(id) == 0) {
                if (bars.containsKey(id)) disable(p);
                expires.remove(id);
                p.sendMessage("§7Le vol Statio-Lytras est terminé.");
            }
            if (!enabled.contains(id)) continue;
            if (nativeFlight(p) || !p.getAllowFlight()) {
                disable(p);
                continue;
            }
            enforce(p, p.getLocation());
            if (bars.containsKey(id)) updateBar(p);
        }
    }

    private boolean inCombat(Player player) {
        return plugin.getCombatTagManager() != null
                && plugin.getCombatTagManager().isInCombat(player.getUniqueId());
    }

    private boolean isStatio(ItemStack stack) {
        return stack != null && items.getCustomItemType(stack) == CustomItemType.STATIO_LYTRAS;
    }

    private long readUntil(Connection db, UUID uuid) throws SQLException {
        try (var stmt = db.prepareStatement("SELECT statio_until FROM players WHERE uuid = ?")) {
            stmt.setString(1, uuid.toString());
            try (var row = stmt.executeQuery()) {
                return row.next() ? row.getLong(1) : 0L;
            }
        }
    }
}
