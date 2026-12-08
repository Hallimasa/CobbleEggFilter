package com.cobbleeggfilter.filter;

import java.util.ArrayList;
import java.util.List;

import com.cobbleeggfilter.CobbleEggFilter;
import com.cobbleeggfilter.filter.EggFilterConfig.Mode;
import com.cobbleeggfilter.filter.EggFilterConfig.TriState;
import com.cobblemon.mod.common.api.pokemon.Natures;
import com.cobblemon.mod.common.pokemon.Nature;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

/** Textos (traduzíveis) usados no tooltip do item e na tela do filtro. */
public final class EggFilterText {
	private EggFilterText() {
	}

	public static MutableComponent tr(String key, Object... args) {
		return Component.translatable(CobbleEggFilter.MOD_ID + "." + key, args);
	}

	public static MutableComponent criterion(String name) {
		return tr("criterion." + name);
	}

	public static MutableComponent any() {
		return tr("value.any");
	}

	public static MutableComponent triState(TriState s) {
		return tr("value." + s.getSerializedName());
	}

	public static MutableComponent mode(Mode m) {
		return tr("mode." + m.getSerializedName());
	}

	public static MutableComponent modeDescription(Mode m) {
		return tr("mode." + m.getSerializedName() + ".description");
	}

	public static MutableComponent ivs(int min) {
		return min <= 0 ? any() : tr("value.ivs_at_least", min);
	}

	public static MutableComponent nature(String id) {
		if (id == null || id.isEmpty())
			return any();
		Nature nature = Natures.getNature(ResourceLocation.fromNamespaceAndPath("cobblemon", id));
		return nature != null ? Component.translatable(nature.getDisplayName()) : Component.literal(id);
	}

	private static final String[] STAT_KEYS = { "hp", "attack", "defence", "special_attack", "special_defence",
		"speed" };

	/** Nome do atributo (0 = HP ... 5 = Velocidade). */
	public static MutableComponent stat(int stat) {
		return tr("stat." + STAT_KEYS[stat]);
	}

	/** Abreviação do atributo, para os botões da tela. */
	public static MutableComponent statShort(int stat) {
		return tr("stat." + STAT_KEYS[stat] + ".short");
	}

	/**
	 * "Rótulo: valor" já resolvido num texto só. O {@code Label} do Create desenha {@code text.plainCopy()}, que
	 * descarta os componentes filhos: por isso o texto inteiro precisa ficar na raiz.
	 */
	public static MutableComponent labeled(MutableComponent label, Component value) {
		return Component.literal(label.getString() + ": " + value.getString());
	}

	/** Linhas do tooltip do item (só os critérios ativos). */
	public static List<Component> summary(EggFilterConfig c) {
		List<Component> lines = new ArrayList<>();
		lines.add(mode(c.mode()).withStyle(ChatFormatting.GOLD));
		if (!c.hasCriteria()) {
			lines.add(Component.literal("- ").append(tr("summary.any_egg")).withStyle(ChatFormatting.GRAY));
			return lines;
		}
		if (!c.nature().isEmpty())
			lines.add(line(criterion("nature"), nature(c.nature())));
		if (c.shiny() != TriState.ANY)
			lines.add(line(criterion("shiny"), triState(c.shiny())));
		if (c.hiddenAbility() != TriState.ANY)
			lines.add(line(criterion("hidden_ability"), triState(c.hiddenAbility())));
		if (c.minPerfectIvs() > 0)
			lines.add(line(criterion("min_perfect_ivs"), ivs(c.minPerfectIvs())));
		if (c.perfectIvStats() != 0) {
			MutableComponent stats = Component.empty();
			boolean first = true;
			for (int stat = 0; stat < EggFilterConfig.STAT_COUNT; stat++) {
				if (!c.requiresPerfectIv(stat))
					continue;
				if (!first)
					stats.append(", ");
				stats.append(stat(stat));
				first = false;
			}
			lines.add(line(criterion("perfect_iv_stats"), stats));
		}
		if (c.eggMoves() != TriState.ANY)
			lines.add(line(criterion("egg_moves"), triState(c.eggMoves())));
		return lines;
	}

	private static Component line(MutableComponent label, Component value) {
		return Component.literal("- ").withStyle(ChatFormatting.GRAY)
			.append(label.withStyle(ChatFormatting.GRAY))
			.append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
			.append(value.copy().withStyle(ChatFormatting.WHITE));
	}
}
