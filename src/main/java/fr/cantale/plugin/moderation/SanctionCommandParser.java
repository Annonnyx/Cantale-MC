package fr.cantale.plugin.moderation;

import java.util.Locale;

/**
 * Parse les commandes vanilla / console de sanction.
 * Les préfixes {@code /}, {@code minecraft:} et {@code bukkit:} sont acceptés.
 */
public final class SanctionCommandParser {

    public enum Action {
        KICK, BAN, BAN_IP, PARDON, PARDON_IP
    }

    public record Parsed(Action action, String target, String reason) {
    }

    private SanctionCommandParser() {
    }

    public static Parsed parse(String raw) {
        if (raw == null) {
            return null;
        }
        String line = raw.trim();
        if (line.startsWith("/")) {
            line = line.substring(1).trim();
        }
        if (line.isEmpty()) {
            return null;
        }
        String[] parts = line.split("\\s+");
        String label = stripNamespace(parts[0]).toLowerCase(Locale.ROOT);
        Action action = switch (label) {
            case "kick" -> Action.KICK;
            case "ban" -> Action.BAN;
            case "ban-ip", "banip" -> Action.BAN_IP;
            case "pardon", "unban" -> Action.PARDON;
            case "pardon-ip", "pardonip", "unbanip" -> Action.PARDON_IP;
            default -> null;
        };
        if (action == null || parts.length < 2) {
            return null;
        }
        String target = parts[1];
        String reason = parts.length >= 3 ? line.substring(line.indexOf(parts[1]) + parts[1].length()).trim() : "";
        return new Parsed(action, target, reason);
    }

    public static String permissionFor(Action action) {
        return switch (action) {
            case KICK -> "minecraft.command.kick";
            case BAN -> "minecraft.command.ban";
            case BAN_IP -> "minecraft.command.ban-ip";
            case PARDON -> "minecraft.command.pardon";
            case PARDON_IP -> "minecraft.command.pardon-ip";
        };
    }

    private static String stripNamespace(String label) {
        int colon = label.indexOf(':');
        return colon >= 0 ? label.substring(colon + 1) : label;
    }
}
