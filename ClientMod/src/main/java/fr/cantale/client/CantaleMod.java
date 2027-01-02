package fr.cantale.client;

import fr.cantale.client.data.ServerDataStore;
import fr.cantale.client.net.CantaleNetworkHandler;
import fr.cantale.client.render.CosmeticRenderer;
import fr.cantale.client.render.TerrainSampler;
import fr.cantale.client.render.WaypointWorldRenderer;
import fr.cantale.client.ui.MapScreen;
import fr.cantale.client.ui.MinimapHud;
import fr.cantale.client.ui.StatusHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Point d'entrée du mod client Cantale.
 *
 * Fournit une vraie carte façon JourneyMap intégrée au serveur Cantale :
 *  - touche M : carte plein écran (terrain, drag souris, molette pour zoomer) ;
 *  - touche N : minimap en haut à droite ;
 *  - overlays serveur (claims colorés par relation, warps, homes, /f spawn) reçus
 *    via le canal plugin {@code cantale:map} quand le serveur exécute le plugin Cantale.
 *
 * Sans serveur Cantale (ou sans handshake), la carte affiche simplement le terrain.
 */
public final class CantaleMod implements ClientModInitializer {

	public static final String MOD_ID = "cantale";
	public static final Logger LOGGER = LoggerFactory.getLogger("Cantale");

	/** Catégorie des touches du mod (visible dans Options → Contrôles). */
	private static final KeyMapping.Category KEY_CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));

	public static KeyMapping openMapKey;
	private static KeyMapping toggleMinimapKey;
    private static KeyMapping menuKey;

	@Override
	public void onInitializeClient() {
		openMapKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.cantale.map",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_M,
				KEY_CATEGORY));
		toggleMinimapKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.cantale.minimap",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_N,
				KEY_CATEGORY));

		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cantale.menu",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_B, KEY_CATEGORY));
        CantaleNetworkHandler.register();
		MinimapHud.init();
		WaypointWorldRenderer.init();
		StatusHud.init();
		CosmeticRenderer.init();

		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_LOAD
				.register(TerrainSampler.INSTANCE::onLoad);
		ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);

		LOGGER.info("[Cantale] Braise initialisé · B accueil · M carte · N minicarte.");
	}

	private void onClientTick(Minecraft client) {
		// Consomme les messages réseau reçus + retry du handshake (thread client uniquement)
		CantaleNetworkHandler.tick(client);
		CosmeticRenderer.tick(client);
        fr.cantale.client.net.BraiseSession.tick(client);
		// Rafraîchissement doux du cache terrain autour du joueur
		TerrainSampler.INSTANCE.tick(client);

		while (menuKey.consumeClick()) {
            if (client.gui.screen() == null && client.getConnection() != null
                    && fr.cantale.client.net.BraiseSession.active()) {
                if (fr.cantale.client.net.BraiseSession.on("classic"))
                    fr.cantale.client.net.BraiseSession.set("classic", 0);
                client.getConnection().sendCommand("cantale");
            }
        }
        while (openMapKey.consumeClick()) {
			if (client.gui.screen() == null && client.player != null && client.level != null) {
				client.gui.setScreen(new MapScreen());
			}
		}
		while (toggleMinimapKey.consumeClick()) {
			if (client.gui.screen() == null) MinimapHud.toggle();
		}
	}

	/**
	 * Nom du monde serveur correspondant à la dimension actuellement affichée
	 * (mapping reçu dans le {@code welcome}, défauts Bukkit usuels sinon) :
	 * utilisé pour filtrer claims et marqueurs.
	 */
	public static String getServerWorldName() {
		return ServerDataStore.currentServerWorld(Minecraft.getInstance().level);
	}
}
