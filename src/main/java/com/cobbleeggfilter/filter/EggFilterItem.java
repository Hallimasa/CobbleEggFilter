package com.cobbleeggfilter.filter;

import java.util.List;

import com.cobbleeggfilter.ModRegistry;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.logistics.filter.FilterItemStack;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Filtro de Ovos Pokémon: um novo tipo de filtro do Create, irmão do Filtro de Lista, do Filtro de Atributos e do
 * Filtro de Pacotes. Como o Create 6 chama {@link #makeStackWrapper(ItemStack)} para qualquer {@link FilterItem},
 * ele funciona em todo lugar que aceita filtros (funis, esteiras, braços, Stock Keeper, ...).
 */
public class EggFilterItem extends FilterItem {

	public EggFilterItem(Properties properties) {
		super(properties);
	}

	public static EggFilterConfig getConfig(ItemStack filter) {
		return filter.getOrDefault(ModRegistry.EGG_FILTER_CONFIG.get(), EggFilterConfig.DEFAULT);
	}

	@Override
	public List<Component> makeSummary(ItemStack filter) {
		// Igual aos filtros do Create: sem configuração, sem resumo (o filtro ainda age como filtro de item comum).
		EggFilterConfig config = filter.get(ModRegistry.EGG_FILTER_CONFIG.get());
		return config == null ? List.of() : EggFilterText.summary(config);
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return EggFilterMenu.create(id, inv, player.getMainHandItem());
	}

	@Override
	public DataComponentType<?> getComponentType() {
		return ModRegistry.EGG_FILTER_CONFIG.get();
	}

	@Override
	public FilterItemStack makeStackWrapper(ItemStack filter) {
		return new EggFilterItemStack(filter);
	}

	@Override
	public ItemStack[] getFilterItems(ItemStack stack) {
		return new ItemStack[0];
	}
}
