package com.cobbleeggfilter.filter;

import com.cobbleeggfilter.ModRegistry;
import com.cobbleeggfilter.egg.EggReader;
import com.simibubi.create.content.logistics.filter.FilterItemStack;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * O "wrapper" que o Create usa para testar itens contra o filtro (funis, esteiras, braços mecânicos,
 * Stock Keeper, etc.). O Create cria isto via {@link EggFilterItem#makeStackWrapper(ItemStack)}.
 */
public class EggFilterItemStack extends FilterItemStack {
	private final EggFilterConfig.Compiled compiled;

	public EggFilterItemStack(ItemStack filter) {
		super(filter);
		compiled = filter.getOrDefault(ModRegistry.EGG_FILTER_CONFIG.get(), EggFilterConfig.DEFAULT).compile();
	}

	@Override
	public boolean test(Level level, ItemStack stack, boolean matchNBT) {
		return compiled.test(stack, EggReader.canDecrypt(level));
	}

	@Override
	public boolean test(Level level, FluidStack stack, boolean matchNBT) {
		return false;
	}
}
