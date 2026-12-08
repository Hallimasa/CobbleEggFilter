package com.cobbleeggfilter;

import org.slf4j.Logger;

import com.cobbleeggfilter.command.EggFilterCommand;
import com.cobbleeggfilter.egg.EggReader;
import com.cobbleeggfilter.network.EggFilterConfigPayload;
import com.cobbleeggfilter.test.EggFilterGameTests;
import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@Mod(CobbleEggFilter.MOD_ID)
public class CobbleEggFilter {
	public static final String MOD_ID = "cobbleeggfilter";
	public static final Logger LOGGER = LogUtils.getLogger();

	private static final ResourceLocation CREATE_BASE_TAB = ResourceLocation.fromNamespaceAndPath("create", "base");
	private static final ResourceLocation CREATE_ATTRIBUTE_FILTER =
		ResourceLocation.fromNamespaceAndPath("create", "attribute_filter");

	public CobbleEggFilter(IEventBus modBus) {
		ModRegistry.register(modBus);
		modBus.addListener(EggFilterConfigPayload::register);
		modBus.addListener(CobbleEggFilter::addToCreativeTab);
		NeoForge.EVENT_BUS.addListener(EggFilterCommand::register);
		// Em singleplayer, trocar de mundo não pode reaproveitar leituras (e chaves) do mundo anterior.
		NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> EggReader.clearCache());

		// Testes automatizados só no ambiente de desenvolvimento (./gradlew runGameTestServer)
		if (!FMLEnvironment.production)
			modBus.addListener((RegisterGameTestsEvent event) -> event.register(EggFilterGameTests.class));
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (!event.getTabKey().location().equals(CREATE_BASE_TAB))
			return;
		// Como os filtros do Create: o item sai sem configuração.
		ItemStack filter = new ItemStack(ModRegistry.EGG_FILTER.get());
		ItemStack attributeFilter = new ItemStack(BuiltInRegistries.ITEM.get(CREATE_ATTRIBUTE_FILTER));
		try {
			event.insertAfter(attributeFilter, filter, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
		} catch (RuntimeException e) {
			event.accept(filter);
		}
	}
}
