package fr.cantale.plugin.network;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Lit le protocole client via ViaVersion s'il est chargé. Aucune dépendance Maven :
 * Via reste un plugin serveur (softdepend).
 */
public final class ViaProtocolLookup {

    private ViaProtocolLookup() {
    }

    public static boolean viaPresent() {
        return Bukkit.getPluginManager().getPlugin("ViaVersion") != null;
    }

    /**
     * @return protocole Via, ou {@code null} si Via est absent / joueur inconnu de Via
     */
    public static Integer playerProtocol(Player player) {
        if (player == null) {
            return null;
        }
        return playerProtocol(player.getUniqueId());
    }

    public static Integer playerProtocol(UUID uuid) {
        if (uuid == null || !viaPresent()) {
            return null;
        }
        try {
            Class<?> via = Class.forName("com.viaversion.viaversion.api.Via");
            Object api = via.getMethod("getAPI").invoke(null);
            Method version = api.getClass().getMethod("getPlayerVersion", UUID.class);
            Object result = version.invoke(api, uuid);
            if (result instanceof Integer protocol) {
                return protocol;
            }
            if (result instanceof Number number) {
                return number.intValue();
            }
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
        return null;
    }
}
