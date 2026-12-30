package fr.cantale.plugin.chatbot.faq;

import java.time.Clock;
import java.util.LinkedHashMap;

/** Délai confirmé seulement à la remise. Un retour tardif ne peut pas écraser la réservation suivante. */
public final class FaqCooldownManager {
    public record Reservation(String key, long until, int seconds) {}
    private final LinkedHashMap<String, Reservation> active = new LinkedHashMap<>();
    private final Clock clock;
    public FaqCooldownManager(Clock clock) { this.clock = clock; }

    public synchronized Reservation reserve(String key, int seconds) {
        long now = clock.millis();
        var last = active.get(key);
        if (last != null && last.until() > now) return null;
        if (active.size() >= 8192) {
            active.values().removeIf(value -> value.until() <= now);
            if (active.size() >= 8192) return null;
        }
        Reservation lease = new Reservation(key, now + 15_000, seconds);
        active.put(key, lease);
        return lease;
    }

    public synchronized void finish(Reservation lease, boolean sent) {
        if (active.get(lease.key()) != lease) return;
        if (!sent || lease.seconds() == 0) active.remove(lease.key());
        else active.put(lease.key(), new Reservation(lease.key(), clock.millis() + lease.seconds() * 1000L, 0));
    }
}
