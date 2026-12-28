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
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Statio-Lytras : consommable, vol libre 15 min. Le temps s'ajoute.
 */
public final class StatioLytrasService implements Listener {

    public static final int DURATION_SECONDS = 15 * 60;

    private final CantalePlugin plugin;
    private final CustomItemManager items = new CustomItemManager();
    private BukkitTask task;

    public StatioLytrasService(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public boolean isActive(UUID uuid) {
        return remainingSeconds(uuid) > 0;
    }

    public int remainingSeconds(UUID uuid) {
        long until = readUntil(uuid);
        long now = System.currentTimeMillis() / 1000L;
        return (int) Math.max(0L, until - now);
    }

    public boolean activate(Player player) {
        if (player == null) {
            return false;
        }
        if (inCombat(player)) {
            player.sendMessage("§8[§6Cantale§8] §cPas de Statio-Lytras en combat.");
            return false;
        }
        long now = System.currentTimeMillis() / 1000L;
        long until = Math.max(now, readUntil(player.getUniqueId())) + DURATION_SECONDS;
        writeUntil(player.getUniqueId(), until);
        player.setAllowFlight(true);
        player.setFlying(true);
        player.sendMessage("§8[§6Cantale§8] §aStatio-Lytras : vol libre §e"
                + remainingSeconds(player.getUniqueId()) + " s§a.");
        return true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (isActive(player.getUniqueId()) && !inCombat(player)) {
            player.setAllowFlight(true);
            player.setFlying(true);
        }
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
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!isActive(player.getUniqueId())) {
                continue;
            }
            if (inCombat(player)) {
                if (player.isFlying() || player.getAllowFlight()) {
                    player.setFlying(false);
                    player.setAllowFlight(false);
                }
                continue;
            }
            if (!player.getAllowFlight()) {
                player.setAllowFlight(true);
            }
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            long until = readUntil(player.getUniqueId());
            if (until <= 0) {
                continue;
            }
            if (until <= System.currentTimeMillis() / 1000L) {
                writeUntil(player.getUniqueId(), 0L);
                if (!stillAllowedToFly(player)) {
                    player.setFlying(false);
                    player.setAllowFlight(false);
                }
                player.sendMessage("§8[§6Cantale§8] §7Le vol Statio-Lytras est terminé.");
            }
        }
    }

    private boolean stillAllowedToFly(Player player) {
        if (player.hasPermission("cantale.admin")) {
            return true;
        }
        var fly = plugin.getFlyCommand();
        if (fly == null) {
            return false;
        }
        if (isActive(player.getUniqueId())) {
            return true;
        }
        return fly.canFly(player) && fly.inOwnClaim(player);
    }

    private boolean inCombat(Player player) {
        return plugin.getCombatTagManager() != null
                && plugin.getCombatTagManager().isInCombat(player.getUniqueId());
    }

    private boolean isStatio(ItemStack stack) {
        return stack != null && items.getCustomItemType(stack) == CustomItemType.STATIO_LYTRAS;
    }

    private long readUntil(UUID uuid) {
        String sql = "SELECT statio_until FROM players WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return Math.max(0L, rs.getLong("statio_until"));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Statio] lecture : " + e.getMessage());
        }
        return 0L;
    }

    private void writeUntil(UUID uuid, long until) {
        String sql = "UPDATE players SET statio_until = ? WHERE uuid = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, Math.max(0L, until));
            stmt.setString(2, uuid.toString());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Statio] écriture : " + e.getMessage());
        }
    }
}
