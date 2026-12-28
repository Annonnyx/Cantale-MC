package fr.cantale.plugin.moderation;

import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Évite le double envoi Discord quand une commande et un kick
 * (ou {@code /moderation} et {@link org.bukkit.event.player.PlayerKickEvent})
 * décrivent la même sanction.
 */
public final class SanctionDedup {

    public static final long WINDOW_MS = 5_000L;

    private final ConcurrentHashMap<String, Long> recent = new ConcurrentHashMap<>();
    private final long windowMs;

    public SanctionDedup() {
        this(WINDOW_MS);
    }

    public SanctionDedup(long windowMs) {
        this.windowMs = Math.max(1L, windowMs);
    }

    /**
     * @return true si cette sanction doit être publiée (première fois dans la fenêtre)
     */
    public boolean claim(String action, String target) {
        if (action == null || target == null || target.isBlank()) {
            return false;
        }
        String key = action.toLowerCase(Locale.ROOT) + "|" + target.toLowerCase(Locale.ROOT);
        long now = System.currentTimeMillis();
        Long previous = recent.get(key);
        if (previous != null && now - previous < windowMs) {
            return false;
        }
        recent.put(key, now);
        return true;
    }
}
