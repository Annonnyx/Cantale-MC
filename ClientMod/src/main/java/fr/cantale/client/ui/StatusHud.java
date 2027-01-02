package fr.cantale.client.ui;

import fr.cantale.client.data.ServerDataStore;
import fr.cantale.client.net.BraiseSession;
import fr.cantale.client.render.ClaimColors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * HUD Saison 1 : barre de combat tag lissée entre deux paquets serveur,
 * boussole de cap et territoire (royaume / claim / wilderness). Aucun cœur de vies.
 *
 * <p>Aucune lecture disque. Les textes dynamiques ne sont reconstruits que lorsque
 * la valeur affichée change (seconde de combat, chunk ou index de royaumes).
 */
public final class StatusHud {

	private static final Identifier LAYER_ID = Identifier.fromNamespaceAndPath("cantale", "status");

	private static final String[] FACING = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

	private static final int PANEL = 0xE3211711;

	private static Component combatLine = Component.empty();
	private static int combatSecond = -1;
	private static String combatOpponent = "";

	private static Component territoryLine = Component.empty();
	private static int territoryRgb = ClaimColors.WILDERNESS;
	private static long territoryPack = Long.MIN_VALUE;
	private static long territoryMeta = Long.MIN_VALUE;
	private static String territoryWorld = "";

	private StatusHud() {
	}

	public static void init() {
		HudElementRegistry.addLast(LAYER_ID, (context, tickCounter) -> render(context));
	}

	private static void render(GuiGraphicsExtractor context) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null) return;
		if (!ServerDataStore.isServerSupportsMod()) return;
		if (client.gui.screen() != null || client.gui.hud.isHidden()) return;
		if (client.getDebugOverlay().showDebugScreen()) return;

		Font text = client.font;
		ServerDataStore.HudState hud = ServerDataStore.hud();

		int combatShownMs = 0;
		boolean showCombat = false;
		if (hud != null && hud.combatRemainingMs() > 0 && hud.combatMaxMs() > 0) {
			long elapsed = System.currentTimeMillis() - hud.receivedAtMs();
			combatShownMs = (int) Math.max(0L, hud.combatRemainingMs() - elapsed);
			if (combatShownMs > hud.combatMaxMs()) combatShownMs = hud.combatMaxMs();
			showCombat = combatShownMs > 0;
			if (showCombat) refreshCombatLine(combatShownMs, hud.opponent());
		}

		String world = ServerDataStore.currentServerWorld(client.level);
		int chunkX = client.player.getBlockX() >> 4;
		int chunkZ = client.player.getBlockZ() >> 4;
		refreshTerritory(world, chunkX, chunkZ);

		int facing = facingIndex(client.player.getYRot());
		String facingLabel = FACING[facing];

		int pad = 4;
		int combatWidth = showCombat ? Math.max(108, text.width(combatLine)) : 0;
		int territoryWidth = 20 + text.width(territoryLine);
		int contentWidth = Math.max(combatWidth, territoryWidth);
		int panelW = contentWidth + pad * 2;
		int panelH = pad + (showCombat ? 16 : 0) + 12 + pad;

		panelW = Math.min(panelW, context.guiWidth()/2);
        int x = BraiseSession.on("left") ? context.guiWidth()-panelW-6 : 6;
		int y = 6+BraiseSession.vertical("hudY",context.guiHeight()-panelH-96);
        int room = Math.min(235,context.guiWidth()/2 - 14);
        int ax = BraiseSession.on("left") ? context.guiWidth()-room-6 : 6;
        if (!showCombat && !BraiseSession.on("hideQuest") && BraiseSession.goal>0) {
            int by = y+panelH+4;
            context.fill(ax,by,ax+room,by+37,PANEL);
            context.fill(ax,by,ax+2,by+37,0xffff995a);
            context.text(text,text.plainSubstrByWidth(BraiseSession.quest,room-12),ax+6,by+5,0xffffeed6,false);
            context.text(text,BraiseSession.done+" / "+BraiseSession.goal,ax+6,by+17,0xffffb471,false);
            int bar=Math.clamp((long)(room-12)*BraiseSession.done/BraiseSession.goal,0,room-12);
            context.fill(ax+6,by+29,ax+room-6,by+32,0xff483225);
            context.fill(ax+6,by+29,ax+6+bar,by+32,0xffff995a);
        }
        String toast=BraiseSession.toast();
        if(!toast.isEmpty()){
            int ty=8+BraiseSession.vertical("toastY",context.guiHeight()-84);
            if(ty<y+panelH+44 && ty+18>y)ty=Math.min(context.guiHeight()-43,y+panelH+46);
            context.fill(ax,ty,ax+room,ty+18,PANEL);
            context.text(text,text.plainSubstrByWidth(toast,room-10),ax+5,ty+5,0xffffcd9f,false);
        }
		context.fill(x, y, x + panelW, y + panelH, PANEL);
		context.fill(x, y, x + 2, y + panelH, 0xFF000000 | territoryRgb);

		int cursor = y + pad;
		int left = x + pad + 2;
		if (showCombat && hud != null) {
			context.text(text, text.plainSubstrByWidth(combatLine.getString(),panelW-10), left, cursor, 0xFFFFC2A8, true);
			int barY = cursor + 9;
			int fill = (int) ((long) combatShownMs * 108 / hud.combatMaxMs());
			if (fill < 1) fill = 1;
			if (fill > 108) fill = 108;
			context.fill(left, barY, left + 108, barY + 3, 0xFF2A1A1A);
			context.fill(left, barY, left + fill, barY + 3, combatColor(combatShownMs, hud.combatMaxMs()));
			cursor += 16;
		}

		int compassX = left;
		int compassY = cursor;
		context.fill(compassX, compassY, compassX + 16, compassY + 11, 0xFF000000 | territoryRgb);
		context.fill(compassX + 1, compassY + 1, compassX + 15, compassY + 10, 0xFF16161E);
		int facingWidth = text.width(facingLabel);
		context.text(text, facingLabel, compassX + 8 - facingWidth / 2, compassY + 2, 0xFFFFFFFF, true);
		context.text(text, text.plainSubstrByWidth(territoryLine.getString(),panelW-29), compassX + 20, compassY + 2, 0xFF000000 | territoryRgb, true);
	}

	private static void refreshCombatLine(int shownMs, String opponent) {
		int second = (shownMs + 999) / 1000;
		String opp = opponent == null ? "" : opponent;
		if (second == combatSecond && opp.equals(combatOpponent)) return;
		combatSecond = second;
		combatOpponent = opp;
		String seconds = Integer.toString(second);
		combatLine = opp.isEmpty()
				? Component.translatable("cantale.hud.combat", seconds)
				: Component.translatable("cantale.hud.combat_opponent", seconds, opp);
	}

	private static void refreshTerritory(String world, int chunkX, int chunkZ) {
		long meta = ServerDataStore.metaVersion();
		long packed = ServerDataStore.pack(chunkX, chunkZ);
		if (packed == territoryPack && meta == territoryMeta && world.equals(territoryWorld)) return;
		territoryPack = packed;
		territoryMeta = meta;
		territoryWorld = world;

		ServerDataStore.ClaimCell cell = ServerDataStore.cellAt(world, chunkX, chunkZ);
		if (cell == null) {
			territoryRgb = ClaimColors.WILDERNESS;
			territoryLine = Component.translatable("cantale.territory.wilderness");
			return;
		}
		territoryRgb = ClaimColors.rgb(cell.rel());
		ServerDataStore.FactionCard card = ServerDataStore.faction(cell.factionId());
		String name = card != null ? card.name() : "";
		if ("OWN".equals(cell.rel())) {
			MutableComponent line = Component.translatable("cantale.territory.faction");
			if (!name.isEmpty()) line.append(Component.literal(" · " + name));
			territoryLine = line;
			return;
		}
		MutableComponent line = Component.translatable("cantale.territory.claim");
		if (!name.isEmpty()) line.append(Component.literal(" · " + name));
		line.append(Component.literal(" · ")).append(Component.translatable(ClaimColors.translationKey(cell.rel())));
		territoryLine = line;
	}

	private static int combatColor(int shownMs, int maxMs) {
		int ratio = (int) Math.min(255L, shownMs * 255L / maxMs);
		int green = 36 + ratio * 130 / 255;
		return 0xFF000000 | (220 << 16) | (green << 8) | 0x28;
	}

	/** Même découpage 8 directions que la flèche de la carte (nord en haut). */
	private static int facingIndex(float yaw) {
		return (int) Math.floor(((yaw % 360 + 360 + 180 + 22.5) % 360) / 45.0) & 7;
	}
}
