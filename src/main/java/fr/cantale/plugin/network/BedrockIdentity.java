package fr.cantale.plugin.network;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Identité Floodgate sans dépendance compile. UUID Bedrock distinct, même flux {@code /link}.
 */
public final class BedrockIdentity {

    private BedrockIdentity() {
    }

    public static boolean floodgatePresent() {
        try {
            if (Bukkit.getServer() == null) {
                return false;
            }
            Plugin plugin = Bukkit.getPluginManager().getPlugin("floodgate");
            return plugin != null && plugin.isEnabled();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isBedrock(UUID uuid) {
        if (uuid == null || !floodgatePresent()) {
            return false;
        }
        try {
            Class<?> api = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            Method isFloodgate = api.getMethod("isFloodgatePlayer", UUID.class);
            Object result = isFloodgate.invoke(instance, uuid);
            return Boolean.TRUE.equals(result);
        } catch (ReflectiveOperationException e) {
            return uuid.getMostSignificantBits() == 0L;
        }
    }

    public static boolean isBedrock(Player player) {
        return player != null && isBedrock(player.getUniqueId());
    }

    /**
     * Préfixe Floodgate courant (souvent {@code .}). Chaîne vide si Floodgate absent.
     */
    public static String usernamePrefix() {
        if (!floodgatePresent()) {
            return "";
        }
        try {
            Class<?> api = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            Object prefix = api.getMethod("getPlayerPrefix").invoke(instance);
            return prefix == null ? "." : prefix.toString();
        } catch (ReflectiveOperationException e) {
            return ".";
        }
    }

    public static String stripPrefix(String username) {
        if (username == null) {
            return "";
        }
        String prefix = usernamePrefix();
        if (!prefix.isEmpty() && username.startsWith(prefix)) {
            return username.substring(prefix.length());
        }
        if (username.startsWith(".")) {
            return username.substring(1);
        }
        return username;
    }
}
