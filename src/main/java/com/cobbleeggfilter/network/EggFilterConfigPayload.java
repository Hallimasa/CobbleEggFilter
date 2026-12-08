package com.cobbleeggfilter.network;

import com.cobbleeggfilter.CobbleEggFilter;
import com.cobbleeggfilter.filter.EggFilterConfig;
import com.cobbleeggfilter.filter.EggFilterMenu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: a tela do filtro mudou a configuração. */
public record EggFilterConfigPayload(EggFilterConfig config) implements CustomPacketPayload {
	public static final Type<EggFilterConfigPayload> TYPE = new Type<>(CobbleEggFilter.id("egg_filter_config"));

	public static final StreamCodec<ByteBuf, EggFilterConfigPayload> STREAM_CODEC =
		EggFilterConfig.STREAM_CODEC.map(EggFilterConfigPayload::new, EggFilterConfigPayload::config);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void register(RegisterPayloadHandlersEvent event) {
		event.registrar("1").playToServer(TYPE, STREAM_CODEC, EggFilterConfigPayload::handle);
	}

	private static void handle(EggFilterConfigPayload payload, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (context.player().containerMenu instanceof EggFilterMenu menu)
				menu.config = payload.config().sanitized();
		});
	}
}
