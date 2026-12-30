package fr.cantale.plugin.teleport;

import fr.cantale.plugin.CantalePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.concurrent.ConcurrentSkipListMap;
import java.util.List;
import java.util.Map;

public class WarpManager {

    /** Demi-côté de la zone protégée autour d'un warp public : 8 chunks → carré de 16x16 chunks. */
    public static final int PROTECTION_CHUNK_RADIUS = 8;

    private final CantalePlugin plugin;
    private final WarpDAO warpDAO;
    private final Map<String, Warp> warps;

    public WarpManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.warpDAO = new WarpDAO(plugin);
        this.warps = new ConcurrentSkipListMap<>(String.CASE_INSENSITIVE_ORDER);
    }

    public Warp findWarp(String name) {
        return warps.get(name);
    }

    public boolean createWarp(String name, Location location, boolean event, int radius) {
        if (warps.containsKey(name) || !location.isWorldLoaded()) return false;
        Warp warp = new Warp(0, name, location, event, true, System.currentTimeMillis() / 1000, radius);
        int id = warpDAO.createWarp(warp);
        if (id <= 0) return false;
        warp.setId(id);
        warps.put(name, warp);
        refreshMap();
        return true;
    }

    public boolean deleteWarp(String name) {
        Warp warp = findWarp(name);
        if (warp == null || !warpDAO.deleteWarp(warp.getId())) return false;
        warps.remove(name);
        refreshMap();
        return true;
    }

    public boolean update(Warp warp) {
        Warp previous = findWarp(warp.getName());
        if (previous == null || previous.getId() != warp.getId()
                || !warp.getLocation().isWorldLoaded() || !warpDAO.updateWarp(warp)) return false;
        warps.put(warp.getName(), warp);
        refreshMap();
        return true;
    }

    private void refreshMap() {
        if (plugin.getClientMapBridge() != null) plugin.getClientMapBridge().refreshMarkersForAll();
    }

    public boolean isPvpProtected(Location location) {
        for (Warp warp : warps.values()) if (warp.protects(location)) return true;
        return false;
    }

    private boolean mayTravel(Player player) {
        return (plugin.getCombattantManager() == null || !plugin.getCombattantManager().isCombattant(player.getUniqueId()))
                && (plugin.getMinigameManager() == null || !plugin.getMinigameManager().isInEvent(player.getUniqueId()));
    }

    public boolean teleportWarp(Player player, String name) {
        Warp warp = findWarp(name);
        if (warp == null) {
            player.sendMessage("§8[§6Cantale§8] §cWarp §e" + name + " §cinexistant.");
            return false;
        }

        var games = plugin.getMinigameManager();
        if (games != null && games.usesSpawn(warp.getId())) {
            String error = games.join(player);
            if (error != null) player.sendMessage("§c" + error);
            return error == null;
        }
        Location dest = warp.getLocation();
        if (!warp.isActive() || !dest.isWorldLoaded() || !mayTravel(player)) {
            player.sendMessage("§cDestination fermée, monde indisponible ou déplacement interdit dans ton mode actuel.");
            return false;
        }
        return plugin.getTeleportDelayManager().requestTeleport(player, dest, false, true, () -> {
            // Le warp peut avoir été déplacé, fermé ou recréé durant le délai ou le chargement du chunk.
            if (findWarp(name) != warp || !dest.isWorldLoaded() || !mayTravel(player)
                    || (games != null && games.usesSpawn(warp.getId())) || !player.teleport(dest)) {
                player.sendMessage("§cTéléportation annulée. Vérifie la destination et réessaie.");
                return false;
            }
            player.sendMessage("§aTéléporté à §e" + warp.getName() + "§a.");
            return true;
        });
    }

    public List<Warp> getWarps() {
        return List.copyOf(warps.values());
    }

    /**
     * Renvoie le warp public actif dont la zone protégée couvre {@code location}, sinon null.
     * La zone est un carré de 16x16 chunks : de 8 chunks avant à 7 chunks après le chunk
     * du warp sur chaque axe (le chunk du warp est inclus).
     */
    public Warp getProtectedWarpAt(Location location) {
        if (location == null || location.getWorld() == null) {
            return null;
        }
        int chunkX = location.getBlockX() >> 4;
        int chunkZ = location.getBlockZ() >> 4;
        for (Warp warp : warps.values()) {
            if (!warp.isActive()) {
                continue;
            }
            Location warpLoc = warp.getLocation();
            if (!warpLoc.isWorldLoaded()
                    || !warpLoc.getWorld().getName().equals(location.getWorld().getName())) {
                continue;
            }
            int warpChunkX = warpLoc.getBlockX() >> 4;
            int warpChunkZ = warpLoc.getBlockZ() >> 4;
            if (chunkX >= warpChunkX - PROTECTION_CHUNK_RADIUS && chunkX < warpChunkX + PROTECTION_CHUNK_RADIUS
                    && chunkZ >= warpChunkZ - PROTECTION_CHUNK_RADIUS && chunkZ < warpChunkZ + PROTECTION_CHUNK_RADIUS) {
                return warp;
            }
        }
        return null;
    }

    public boolean isProtectedZone(Location location) {
        return getProtectedWarpAt(location) != null;
    }

    public void list(Player player, boolean eventsOnly, boolean admin) {
        int count = 0;
        for (Warp warp : warps.values()) {
            if (eventsOnly && !warp.isEvent()) continue;
            boolean available = warp.isActive() && warp.getLocation().isWorldLoaded();
            if (!available && !admin) continue;
            String name = warp.getName();
            Component line = Component.text((warp.isEvent() ? "Événement · " : "Warp · ") + name,
                    available ? NamedTextColor.YELLOW : NamedTextColor.GRAY);
            if (available) {
                boolean session = plugin.getMinigameManager() != null && plugin.getMinigameManager().usesSpawn(warp.getId());
                if (session) line = line.append(Component.text(" · rejoindre le mini-jeu"));
                line = line.clickEvent(ClickEvent.runCommand("/warp tp " + name))
                        .hoverEvent(Component.text("Cliquer pour rejoindre"));
            } else line = line.append(Component.text(warp.isActive() ? " (monde absent)" : " (fermé)"));
            if (warp.getPvpRadius() > 0) line = line.append(Component.text(
                    " · sans PvP sur " + warp.getPvpRadius() + " blocs", NamedTextColor.GREEN));
            if (admin) line = line.append(Component.text(" [Gérer]", NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand("/warp info " + name)));
            player.sendMessage(line);
            count++;
        }
        if (count == 0) player.sendMessage(eventsOnly ? "§7Aucun événement accessible." : "§7Aucun warp disponible.");
    }

    public void loadWarps() {
        List<Warp> loaded = warpDAO.getAllWarps();
        for (Warp warp : loaded) {
            warps.put(warp.getName(), warp);
        }
    }
}
