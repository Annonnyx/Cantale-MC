package fr.cantale.plugin.listeners;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.moderation.SanctionCommandParser;
import fr.cantale.plugin.moderation.SanctionRelay;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.server.ServerCommandEvent;

/**
 * Relais durable des kicks / bans / pardons vanilla, console, plugin et anti-cheat.
 */
public final class SanctionRelayListener implements Listener {

    private final CantalePlugin plugin;

    public SanctionRelayListener(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        handleCommand(event.getPlayer(), event.getMessage());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onServerCommand(ServerCommandEvent event) {
        handleCommand(event.getSender(), event.getCommand());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        SanctionRelay relay = plugin.getSanctionRelay();
        if (relay == null) {
            return;
        }
        PlayerKickEvent.Cause cause = event.getCause();
        if (isIgnoredCause(cause)) {
            return;
        }
        String reason = stripColors(event.getReason());
        if (isNonStaffKick(reason)) {
            return;
        }
        if (!plugin.getConfigManager().isLivesGameplayEnabled() && isLifeBanReason(reason)) {
            return;
        }

        Player player = event.getPlayer();
        String target = player.getName();
        SanctionRelay.PendingKick pending = relay.consumeKick(target);
        String actor = pending != null ? pending.actor() : null;
        if ((reason == null || reason.isBlank()) && pending != null) {
            reason = pending.reason();
        }

        boolean banned = cause == PlayerKickEvent.Cause.BANNED
                || cause == PlayerKickEvent.Cause.IP_BANNED
                || isBanned(player);
        if (banned) {
            if (cause == PlayerKickEvent.Cause.IP_BANNED) {
                relay.banIp(target, actorOr(actor, "serveur"), blankTo(reason, "Ban IP"));
            } else {
                relay.ban(target, actorOr(actor, sourceFromReason(reason)), blankTo(reason, "Banni"));
            }
            return;
        }
        if (cause == PlayerKickEvent.Cause.KICK_COMMAND
                || cause == PlayerKickEvent.Cause.KICKED
                || cause == PlayerKickEvent.Cause.PLUGIN
                || cause == PlayerKickEvent.Cause.UNKNOWN) {
            String source = actorOr(actor, sourceFromReason(reason));
            relay.kick(target, source, blankTo(reason, "Expulsé"));
        }
    }

    private void handleCommand(CommandSender sender, String raw) {
        SanctionRelay relay = plugin.getSanctionRelay();
        if (relay == null) {
            return;
        }
        SanctionCommandParser.Parsed parsed = SanctionCommandParser.parse(raw);
        if (parsed == null) {
            return;
        }
        if (!canRun(sender, parsed.action())) {
            return;
        }
        String actor = sender instanceof ConsoleCommandSender ? "Console" : sender.getName();
        String reason = parsed.reason();
        switch (parsed.action()) {
            case KICK -> relay.rememberKick(parsed.target(), actor, reason);
            case BAN -> relay.ban(parsed.target(), actor, blankTo(reason, "Banni"));
            case BAN_IP -> relay.banIp(parsed.target(), actor, blankTo(reason, "Ban IP"));
            case PARDON -> relay.unban(parsed.target(), actor, blankTo(reason, "Pardon"));
            case PARDON_IP -> relay.unbanIp(parsed.target(), actor, blankTo(reason, "Pardon IP"));
        }
    }

    private static boolean canRun(CommandSender sender, SanctionCommandParser.Action action) {
        if (sender instanceof ConsoleCommandSender || sender.isOp()) {
            return true;
        }
        if (sender.hasPermission(SanctionCommandParser.permissionFor(action))) {
            return true;
        }
        return sender.hasPermission("cantale.admin") || sender.hasPermission("cantale.moderator");
    }

    private static boolean isIgnoredCause(PlayerKickEvent.Cause cause) {
        return switch (cause) {
            case WHITELIST, FLYING_PLAYER, FLYING_VEHICLE, TIMEOUT, IDLING,
                    INVALID_VEHICLE_MOVEMENT, INVALID_PLAYER_MOVEMENT, INVALID_ENTITY_ATTACKED,
                    INVALID_PAYLOAD, INVALID_COOKIE, SPAM, ILLEGAL_ACTION, ILLEGAL_CHARACTERS,
                    OUT_OF_ORDER_CHAT, UNSIGNED_CHAT, CHAT_VALIDATION_FAILED,
                    EXPIRED_PROFILE_PUBLIC_KEY, INVALID_PUBLIC_KEY_SIGNATURE,
                    TOO_MANY_PENDING_CHATS, SELF_INTERACTION, DUPLICATE_LOGIN,
                    RESOURCE_PACK_REJECTION, RESTART_COMMAND -> true;
            default -> false;
        };
    }

    private static boolean isNonStaffKick(String reason) {
        if (reason == null) {
            return false;
        }
        String lower = reason.toLowerCase();
        return lower.contains("inactivité")
                || lower.contains("inactivite")
                || lower.contains("afk")
                || lower.contains("redémarr")
                || lower.contains("restart");
    }

    private static boolean isLifeBanReason(String reason) {
        if (reason == null) {
            return false;
        }
        String lower = reason.toLowerCase();
        return lower.contains("plus de vies") || lower.contains("0 vie");
    }

    private static boolean isBanned(Player player) {
        try {
            if (Bukkit.getBanList(BanList.Type.NAME).isBanned(player.getName())) {
                return true;
            }
        } catch (Exception ignored) {
        }
        try {
            return Bukkit.getBanList(BanList.Type.PROFILE).isBanned(player.getName());
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String sourceFromReason(String reason) {
        if (reason == null) {
            return "serveur";
        }
        String lower = reason.toLowerCase();
        if (lower.contains("anticheat") || lower.contains("éjecté de cantale") || lower.contains("ejecte de cantale")) {
            return "AntiCheat";
        }
        if (lower.contains("cantale-web") || lower.contains("ban admin (site)")) {
            return "Site";
        }
        return "serveur";
    }

    private static String actorOr(String actor, String fallback) {
        return actor != null && !actor.isBlank() ? actor : fallback;
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String stripColors(String reason) {
        if (reason == null) {
            return "";
        }
        return reason.replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
    }
}
