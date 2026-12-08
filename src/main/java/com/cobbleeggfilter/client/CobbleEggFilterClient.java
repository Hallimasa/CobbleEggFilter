package com.cobbleeggfilter.client;

import com.cobbleeggfilter.CobbleEggFilter;
import com.cobbleeggfilter.ModRegistry;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = CobbleEggFilter.MOD_ID, value = Dist.CLIENT)
public final class CobbleEggFilterClient {
	private CobbleEggFilterClient() {
	}

	@SubscribeEvent
	public static void registerScreens(RegisterMenuScreensEvent event) {
		event.register(ModRegistry.EGG_FILTER_MENU.get(), EggFilterScreen::new);
	}
}
