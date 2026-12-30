package fr.cantale.plugin.discord;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.UUID;

/** Un bouton de réponse désigne un échange précis, jamais un nom affiché. */
public final class PrivateReplies {
    private record Reply(UUID player, String discord, long expires) {}
    private final LinkedHashMap<UUID, Reply> replies = new LinkedHashMap<>();
    private final Clock clock;

    public PrivateReplies(Clock clock) { this.clock = clock; }

    public synchronized UUID issue(UUID player, String discord) {
        while (replies.size() >= 4096) replies.pollFirstEntry();
        UUID key = UUID.randomUUID();
        replies.put(key, new Reply(player, discord, clock.millis() + 600_000));
        return key;
    }

    public synchronized String resolve(UUID player, String key) {
        var reply = find(key);
        return reply != null && reply.player.equals(player) ? reply.discord : null;
    }

    public synchronized UUID resolveDiscord(String discord, String key) {
        var reply = find(key);
        return reply != null && reply.discord.equals(discord) ? reply.player : null;
    }

    private Reply find(String key) {
        UUID id;
        try {
            id = UUID.fromString(key);
        } catch (IllegalArgumentException ex) {
            return null;
        }
        Reply reply = replies.get(id);
        if (reply == null) return null;
        if (clock.millis() >= reply.expires) {
            replies.remove(id);
            return null;
        }
        return reply;
    }
}
