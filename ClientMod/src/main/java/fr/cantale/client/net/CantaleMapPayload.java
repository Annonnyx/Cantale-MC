package fr.cantale.client.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Payload brut du canal {@code cantale:map} (JSON UTF-8 dans un tableau d'octets).
 * Capacité 64 Ko : le serveur pagine ses messages sous 32 Ko (limite historique Bukkit).
 */
public record CantaleMapPayload(byte[] data) implements CustomPacketPayload {

	public static final Identifier CHANNEL = Identifier.fromNamespaceAndPath("cantale", "map");
	public static final CustomPacketPayload.Type<CantaleMapPayload> ID = new CustomPacketPayload.Type<>(CHANNEL);
	public static final StreamCodec<RegistryFriendlyByteBuf, CantaleMapPayload> CODEC = CustomPacketPayload.codec(
			(payload, buf) -> buf.writeBytes(payload.data()),
			buf -> {
				byte[] bytes = new byte[buf.readableBytes()];
				buf.readBytes(bytes);
				return new CantaleMapPayload(bytes);
			});

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
