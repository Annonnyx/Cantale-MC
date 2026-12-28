package fr.cantale.plugin.network;

import fr.cantale.plugin.CantalePlugin;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;

/**
 * Kick clair pour un client Java dont le protocole est inférieur à 1.21.
 * Bedrock passe par Geyser, qui émule un protocole Java récent.
 */
public final class ProtocolGuardListener implements Listener {

    private final CantalePlugin plugin;

    public ProtocolGuardListener(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onLogin(PlayerLoginEvent event) {
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED) {
            return;
        }
        Player player = event.getPlayer();
        Integer protocol = ViaProtocolLookup.playerProtocol(player);
        if (protocol == null) {
            return;
        }
        if (ProtocolRules.isSupportedJavaProtocol(protocol)) {
            return;
        }
        String text = ChatColor.translateAlternateColorCodes('&',
                "&cCantale Saison 1 exige Java 1.21 ou plus récent.\n"
                        + "&7Mettez Minecraft à jour, ou reconnectez-vous en Bedrock.");
        event.disallow(PlayerLoginEvent.Result.KICK_OTHER,
                LegacyComponentSerializer.legacySection().deserialize(text));
        plugin.getLogger().info("[Protocole] Connexion refusée pour " + player.getName()
                + " : protocole " + protocol + " < " + ProtocolRules.MIN_JAVA_PROTOCOL + ".");
    }
}
