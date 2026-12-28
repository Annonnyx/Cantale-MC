package fr.cantale.plugin.moderation;

import fr.cantale.plugin.CantalePlugin;

import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Relais Discord des sanctions en jeu vers le salon mod-logs.
 * Couvre vanilla, console, {@code /moderation}, site admin et anti-cheat.
 */
public final class SanctionRelay {

    private final CantalePlugin plugin;
    private final SanctionDedup dedup = new SanctionDedup();
    private final ConcurrentHashMap<String, PendingKick> pendingKicks = new ConcurrentHashMap<>();

    public SanctionRelay(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public void rememberKick(String target, String actor, String reason) {
        if (target == null || target.isBlank()) {
            return;
        }
        pendingKicks.put(target.toLowerCase(Locale.ROOT),
                new PendingKick(actor, reason, System.currentTimeMillis()));
    }

    public PendingKick consumeKick(String target) {
        if (target == null) {
            return null;
        }
        PendingKick pending = pendingKicks.remove(target.toLowerCase(Locale.ROOT));
        if (pending == null) {
            return null;
        }
        if (System.currentTimeMillis() - pending.atMs() > SanctionDedup.WINDOW_MS) {
            return null;
        }
        return pending;
    }

    public void kick(String target, String actor, String reason) {
        post("Kick", target, actor, reason, null);
    }

    public void ban(String target, String actor, String reason) {
        post("Ban", target, actor, reason, null);
    }

    public void banIp(String target, String actor, String reason) {
        post("Ban IP", target, actor, reason, null);
    }

    public void unban(String target, String actor, String reason) {
        post("Unban", target, actor, reason, null);
    }

    public void unbanIp(String target, String actor, String reason) {
        post("Unban IP", target, actor, reason, null);
    }

    public void mute(String target, String actor, String reason, String duration) {
        post("Mute", target, actor, reason, duration);
    }

    public void unmute(String target, String actor) {
        post("Unmute", target, actor, null, null);
    }

    private void post(String action, String target, String actor, String reason, String duration) {
        if (target == null || target.isBlank()) {
            return;
        }
        if (!dedup.claim(action, target)) {
            return;
        }
        if (plugin.getDiscordRelay() == null) {
            return;
        }
        StringBuilder body = new StringBuilder();
        body.append("**").append(target).append("**");
        if (actor != null && !actor.isBlank()) {
            body.append(" · par **").append(actor).append("**");
        }
        if (duration != null && !duration.isBlank()) {
            body.append(" · durée ").append(duration);
        }
        if (reason != null && !reason.isBlank()) {
            body.append(" : ").append(reason);
        }
        plugin.getDiscordRelay().sanctions(action, body.toString());
    }

    public record PendingKick(String actor, String reason, long atMs) {
    }
}
