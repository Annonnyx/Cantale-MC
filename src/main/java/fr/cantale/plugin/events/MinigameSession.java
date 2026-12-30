package fr.cantale.plugin.events;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

final class MinigameSession {

    fr.cantale.plugin.teleport.Warp spawn;
    final MinigameType type;
    final boolean tournament;
    final long startedAt;
    final int durationSeconds;
    final Set<UUID> players = ConcurrentHashMap.newKeySet();
    final Set<UUID> spectators = ConcurrentHashMap.newKeySet();
    final Map<UUID, Location> returns = new ConcurrentHashMap<>();
    final Map<UUID, ItemStack[]> inventories = new ConcurrentHashMap<>();
    final Map<UUID, ItemStack[]> armor = new ConcurrentHashMap<>();
    final Map<UUID, ItemStack> offhand = new ConcurrentHashMap<>();
    final Map<UUID, GameMode> modes = new ConcurrentHashMap<>();
    final Map<UUID, ItemStack> confiscatedCantalame = new ConcurrentHashMap<>();
    final Map<UUID, Long> lastMove = new ConcurrentHashMap<>();
    final Map<UUID, Integer> scores = new ConcurrentHashMap<>();
    volatile boolean running = true;

    MinigameSession(MinigameType type, boolean tournament, long startedAt) {
        this.type = type;
        this.tournament = tournament;
        this.startedAt = startedAt;
        this.durationSeconds = MinigameRules.durationSeconds(type);
    }

    boolean contains(UUID uuid) {
        return players.contains(uuid) || spectators.contains(uuid);
    }
}
