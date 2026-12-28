package fr.cantale.plugin.moderation;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MuteManager {

    private final CantalePlugin plugin;
    private final MuteDAO muteDAO;
    private final Map<UUID, Mute> activeMutes;

    public MuteManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.muteDAO = new MuteDAO(plugin);
        this.activeMutes = new HashMap<>();
    }

    public boolean mutePlayer(UUID uuid, String playerName, String reason, long durationSeconds) {
        return mutePlayer(uuid, playerName, reason, durationSeconds, null);
    }

    public boolean mutePlayer(UUID uuid, String playerName, String reason, long durationSeconds, String actor) {
        long mutedAt = System.currentTimeMillis() / 1000;
        Mute mute = new Mute(uuid, playerName, mutedAt, reason, durationSeconds, mutedAt);
        int id = muteDAO.createMute(mute);
        if (id > 0) {
            activeMutes.put(uuid, mute);
            if (plugin.getSanctionRelay() != null) {
                String duration = durationSeconds < 0 ? "permanent" : durationSeconds + " s";
                plugin.getSanctionRelay().mute(playerName, actor, reason, duration);
            }
            return true;
        }
        return false;
    }

    public boolean unmutePlayer(UUID uuid) {
        return unmutePlayer(uuid, null, false);
    }

    public boolean unmutePlayer(UUID uuid, String actor) {
        return unmutePlayer(uuid, actor, true);
    }

    private boolean unmutePlayer(UUID uuid, String actor, boolean relay) {
        Mute mute = activeMutes.get(uuid);
        if (mute == null) return false;
        muteDAO.deleteMute(uuid);
        activeMutes.remove(uuid);
        if (relay && plugin.getSanctionRelay() != null) {
            plugin.getSanctionRelay().unmute(mute.getPlayerName(), actor);
        }
        return true;
    }

    public boolean isMuted(UUID uuid) {
        Mute mute = activeMutes.get(uuid);
        if (mute == null) return false;
        
        if (mute.isExpired()) {
            unmutePlayer(uuid);
            return false;
        }
        
        return true;
    }

    public Mute getMute(UUID uuid) {
        return activeMutes.get(uuid);
    }

    public void loadMutes() {
        List<Mute> mutes = muteDAO.getActiveMutes();
        for (Mute mute : mutes) {
            if (!mute.isExpired()) {
                activeMutes.put(mute.getPlayerUuid(), mute);
            } else {
                muteDAO.deleteMute(mute.getPlayerUuid());
            }
        }
    }

    public void cleanupExpired() {
        for (Mute mute : new HashMap<>(activeMutes).values()) {
            if (mute.isExpired()) {
                unmutePlayer(mute.getPlayerUuid());
            }
        }
    }
}
