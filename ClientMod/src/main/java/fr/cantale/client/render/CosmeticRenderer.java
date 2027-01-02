package fr.cantale.client.render;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.cantale.client.data.ServerDataStore;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * Affiche le titre, l'aura et la cape envoyés par le serveur. Aucun équipement n'est décidé ici.
 */
public final class CosmeticRenderer {

	private static final int EMBER = 0xFF6A1A;
	private static final int AURORA = 0x7AD7FF;
	private static final int LINEN = 0xF4EDE4;
	private static final int BANNER = 0xC9A227;
	private static final int TITLE = 0xFFFFE7A8;
	private static final float VIEW_DISTANCE = 48.0f;

	private CosmeticRenderer() {
	}

	public static void init() {
		LevelRenderEvents.COLLECT_SUBMITS.register(CosmeticRenderer::renderTitles);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.particleEngine == null) {
			return;
		}
		if (!ServerDataStore.isServerSupportsMod()) {
			return;
		}
		if ((client.level.getDefaultClockTime() & 3L) != 0L) {
			return;
		}
		double time = client.level.getDefaultClockTime() * 0.35;
		for (AbstractClientPlayer player : client.level.players()) {
			if (player.distanceToSqr(client.player) > VIEW_DISTANCE * VIEW_DISTANCE) {
				continue;
			}
			ServerDataStore.CosmeticLook look = ServerDataStore.cosmeticOf(
					player.getUUID().toString(), player.getName().getString());
			if (!look.visible()) {
				continue;
			}
			Vec3 pos = player.getPosition(1.0f);
			spawnAura(client, look.aura(), pos, time + player.getId());
			spawnCape(client, look.cape(), player, pos);
		}
	}

	private static void spawnAura(Minecraft client, String aura, Vec3 pos, double time) {
		int color = switch (aura) {
			case "aura_ember" -> EMBER;
			case "aura_aurora" -> AURORA;
            case "aura_gilded" -> 0xFFD658;
			default -> -1;
		};
		if (color < 0) {
			return;
		}
		DustParticleOptions dust = new DustParticleOptions(color, 1.0f);
		for (int i = 0; i < 3; i++) {
			double angle = time + i * Math.PI * 2.0 / 3.0;
			client.particleEngine.createParticle(dust,
					pos.x + Math.cos(angle) * 0.55,
					pos.y + 1.05 + Math.sin(angle) * 0.12,
					pos.z + Math.sin(angle) * 0.55,
					0.0, 0.01, 0.0);
		}
	}

	private static void spawnCape(Minecraft client, String cape, AbstractClientPlayer player, Vec3 pos) {
		int color = switch (cape) {
			case "cape_linen" -> LINEN;
			case "cape_banner" -> BANNER;
            case "cape_royal" -> 0x9D234A;
			default -> -1;
		};
		if (color < 0) {
			return;
		}
		double yaw = Math.toRadians(player.yBodyRot);
		double x = pos.x + Math.sin(yaw) * 0.35;
		double z = pos.z - Math.cos(yaw) * 0.35;
		client.particleEngine.createParticle(new DustParticleOptions(color, 0.85f),
				x, pos.y + 1.15, z, 0.0, -0.01, 0.0);
	}

	private static void renderTitles(LevelRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null || context == null
				|| context.poseStack() == null || context.submitNodeCollector() == null) {
			return;
		}
		if (!ServerDataStore.isServerSupportsMod()) {
			return;
		}
		Camera camera = client.gameRenderer.mainCamera();
		if (camera == null || !camera.isInitialized()) {
			return;
		}
		float tick = 1.0f;
		Vec3 cameraPos = cameraPos(camera, tick);
		Font text = client.font;
		Quaternionf rotation = camera.rotation();
		for (AbstractClientPlayer player : client.level.players()) {
			if (player == client.player && !camera.isDetached()) {
				continue;
			}
			if (player.distanceToSqr(client.player) > VIEW_DISTANCE * VIEW_DISTANCE) {
				continue;
			}
			ServerDataStore.CosmeticLook look = ServerDataStore.cosmeticOf(
					player.getUUID().toString(), player.getName().getString());
			if (look.title().isEmpty()) {
				continue;
			}
			Vec3 head = player.getPosition(tick).add(0.0, player.getBbHeight() + 0.35, 0.0);
			int width = text.width(look.title());
			var matrices = context.poseStack();
			matrices.pushPose();
			matrices.translate(head.x - cameraPos.x, head.y - cameraPos.y, head.z - cameraPos.z);
			matrices.mulPose(rotation.get(new Matrix4f()));
			matrices.scale(-0.025f, -0.025f, 0.025f);
			context.submitNodeCollector().submitText(
					matrices,
					-width / 2.0f,
					0.0f,
					Component.literal(look.title()).getVisualOrderText(),
					false,
					Font.DisplayMode.SEE_THROUGH,
					TITLE,
					0,
					0xF000F0,
					0);
			matrices.popPose();
		}
	}

	private static Vec3 cameraPos(Camera camera, float tick) {
		Vec3 eye = camera.entity().getEyePosition(tick);
		if (!camera.isDetached()) {
			return eye;
		}
		float distance = 4.0f;
		Vector3f forward = new Vector3f(0.0f, 0.0f, -1.0f);
		camera.rotation().transform(forward);
		return eye.subtract(forward.x * distance, forward.y * distance, forward.z * distance);
	}
}
