package com.cobbleeggfilter;

import com.cobbleeggfilter.filter.EggFilterConfig;
import com.cobbleeggfilter.filter.EggFilterItem;
import com.cobbleeggfilter.filter.EggFilterMenu;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRegistry {
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CobbleEggFilter.MOD_ID);
	private static final DeferredRegister.DataComponents COMPONENTS =
		DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CobbleEggFilter.MOD_ID);
	private static final DeferredRegister<MenuType<?>> MENUS =
		DeferredRegister.create(Registries.MENU, CobbleEggFilter.MOD_ID);

	public static final DeferredHolder<DataComponentType<?>, DataComponentType<EggFilterConfig>> EGG_FILTER_CONFIG =
		COMPONENTS.registerComponentType("egg_filter", b -> b.persistent(EggFilterConfig.CODEC)
			.networkSynchronized(EggFilterConfig.STREAM_CODEC));

	public static final DeferredItem<EggFilterItem> EGG_FILTER =
		ITEMS.registerItem("egg_filter", EggFilterItem::new, new Item.Properties());

	public static final DeferredHolder<MenuType<?>, MenuType<EggFilterMenu>> EGG_FILTER_MENU =
		MENUS.register("egg_filter", () -> IMenuTypeExtension.create(
			(id, inv, buf) -> new EggFilterMenu(ModRegistry.EGG_FILTER_MENU.get(), id, inv, buf)));

	private ModRegistry() {
	}

	static void register(IEventBus modBus) {
		ITEMS.register(modBus);
		COMPONENTS.register(modBus);
		MENUS.register(modBus);
	}
}
