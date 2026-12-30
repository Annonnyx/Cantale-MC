package fr.cantale.plugin.chatbot.faq;

import java.time.Clock;
import java.util.*;

/** Une question privée ne quitte jamais le moteur. Seul le sujet peut être transmis avec accord. */
public final class FaqFeedback {
    private record Session(String author, String channel, String topic, long expires, String step) {}
    private final Map<String, Session> sessions = new LinkedHashMap<>();
    private final Map<String, Long> totals = new HashMap<>();
    private final Clock clock;
    public FaqFeedback(Clock clock) { this.clock = clock; }

    public synchronized String open(String author, String channel, String topic) {
        long now = clock.millis();
        sessions.values().removeIf(s -> s.expires <= now);
        if (sessions.size() >= 4096) sessions.remove(sessions.keySet().iterator().next());
        String token = UUID.randomUUID().toString().substring(0, 12);
        sessions.put(token, new Session(author, channel, topic, now + 120000, "answer"));
        count(channel, topic, "shown");
        return token;
    }

    /** Renvoie le sujet uniquement pour une transition valide. */
    public synchronized String act(String token, String author, String channel, String action) {
        Session s = sessions.get(token);
        if (s == null || !s.author.equals(author) || !s.channel.equals(channel) || s.expires <= clock.millis()) return null;
        String next = switch (action) {
            case "utile" -> s.step.equals("answer") ? "done" : null;
            case "non" -> s.step.equals("answer") ? "followup" : null;
            case "staff" -> !s.step.equals("preview") ? "preview" : null;
            case "confirmer" -> s.step.equals("preview") ? "done" : null;
            default -> null;
        };
        if (next == null) return null;
        if ("done".equals(next)) sessions.remove(token);
        else sessions.put(token, new Session(author, channel, s.topic, s.expires, next));
        count(channel, s.topic, action);
        return s.topic;
    }

    private void count(String channel, String topic, String action) {
        totals.merge((channel.equals("mc") ? "Minecraft" : "Discord") + "/" + topic + "/" + action, 1L, Long::sum);
    }

    public synchronized Map<String, Long> totals() { return Map.copyOf(totals); }

    public static String summary(String topic, String contact) {
        return "Demande d’aide FAQ · " + topic + " · Répondre à " + contact;
    }
}
