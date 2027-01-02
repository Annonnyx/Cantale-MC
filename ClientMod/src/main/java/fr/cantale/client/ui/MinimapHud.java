package fr.cantale.client.ui;

import fr.cantale.client.CantaleMod;
import fr.cantale.client.net.BraiseSession;
import fr.cantale.client.render.MapCanvas;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Minimap HUD en haut à droite (touche N pour basculer) : même rendu que l'écran carte,
 * centré sur le joueur, zoom adapté à la distance de rendu. Désactivée quand l'écran carte plein format est ouvert
 * ou quand le F3 (écran de debug) est affiché.
 */
public final class MinimapHud {

	/** Taille de la minimap en pixels (gui-scaled). */
	private static int size;
	/** Marge par rapport au bord de l'écran. */
	private static final int MARGIN = 8;

	private static final Identifier LAYER_ID = Identifier.fromNamespaceAndPath("cantale", "minimap");


	private static MapCanvas canvas;

	private MinimapHud() {
	}

	public static void init() {
		HudElementRegistry.addLast(LAYER_ID, (context, tickCounter) -> {
			if (!isEnabled()) return;
			Minecraft client = Minecraft.getInstance();
			if (client.player == null || client.level == null) return;
			if (client.gui.screen() != null) return;
			if (client.getDebugOverlay().showDebugScreen()) return;
			if (client.gui.hud.isHidden()) return;

			int desired = Math.clamp(BraiseSession.get("scale"),70,120) * (BraiseSession.fighting()? 63 : 108) / 100;
            desired = Math.min(desired, Math.min(context.guiWidth()/3, context.guiHeight()/2));
            if (desired < 32) return;
            if (canvas == null || desired != size) {
                if (canvas != null) canvas.dispose();
                size = desired;
                canvas = new MapCanvas("minimap", size, size);
            }
            int x = BraiseSession.on("left") ? MARGIN : context.guiWidth() - size - MARGIN;
            int y = MARGIN + 7 + BraiseSession.vertical("mapY",context.guiHeight()-size-65);
            // Ne pas dézoomer au-delà des chunks reçus sur les petits serveurs.
            int loadedWidth = 32 * client.options.getEffectiveRenderDistance();
            int zoom = loadedWidth >= 4 * size ? 4 : loadedWidth >= 2 * size ? 2 : 1;
            canvas.draw(context, x, y, client.level, CantaleMod.getServerWorldName(),
                    client.player.getX(), client.player.getZ(), zoom, false, true);

			var tr = client.font;
			int nW = tr.width("N");
			context.text(tr, "N", x + size / 2 - nW / 2, y - 10, 0xFFE53935, true);

			if (BraiseSession.on("hideCoords") || BraiseSession.fighting()) return;
            String coords = "X "+client.player.getBlockX() + "  Z " + client.player.getBlockZ();
			int textWidth = tr.width(coords);
			int cy = y + size + 3;
            int tx = Math.clamp(x+size/2-textWidth/2,4,context.guiWidth()-textWidth-4);
			context.fill(tx - 3, cy,
					tx + textWidth + 3, cy + 11, 0xCC101018);
			context.text(tr, coords, tx, cy + 2, 0xFFE8E8F0, true);
		});
	}

	/** Bascule l'affichage de la minimap (touche N). */
	public static void toggle() {
		BraiseSession.toggle("hideMap");
	}

	public static boolean isEnabled() {
		return !BraiseSession.on("hideMap");
	}
}
