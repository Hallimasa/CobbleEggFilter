package com.cobbleeggfilter.compat.jei;

import com.cobbleeggfilter.CobbleEggFilter;
import com.cobbleeggfilter.ModRegistry;
import com.cobbleeggfilter.filter.EggFilterText;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;

/** Descrição do Filtro de Ovos na aba de informações do JEI. Só é carregado se o JEI estiver instalado. */
@JeiPlugin
public class CobbleEggFilterJeiPlugin implements IModPlugin {
	private static final ResourceLocation UID = CobbleEggFilter.id("jei_plugin");

	@Override
	public ResourceLocation getPluginUid() {
		return UID;
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		registration.addIngredientInfo(ModRegistry.EGG_FILTER.get(), EggFilterText.tr("jei.info.1"),
			EggFilterText.tr("jei.info.2"), EggFilterText.tr("jei.info.3"), EggFilterText.tr("jei.info.4"));
	}
}
