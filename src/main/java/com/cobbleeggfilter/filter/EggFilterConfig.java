package com.cobbleeggfilter.filter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import com.cobbleeggfilter.egg.EggData;
import com.cobbleeggfilter.egg.EggReader;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * Configuração de um Filtro de Ovos. Fica gravada no item como o componente {@code cobbleeggfilter:egg_filter}.
 *
 * @param mode           como combinar os critérios ativos (igual ao filtro de atributos do Create)
 * @param nature         natureza sem namespace (ex.: {@code adamant}); vazio = qualquer
 * @param shiny          shiny sim/não/qualquer
 * @param hiddenAbility  habilidade oculta sim/não/qualquer
 * @param minPerfectIvs  mínimo de IVs em 31 (0 = qualquer, até 6)
 * @param perfectIvStats atributos que precisam estar em 31, como bits na ordem HP, Ataque, Defesa, Atq. Esp.,
 *                       Def. Esp., Velocidade (bit 0 = HP); 0 = nenhum exigido
 * @param eggMoves       tem movimento de ovo sim/não/qualquer
 */
public record EggFilterConfig(
	Mode mode,
	String nature,
	TriState shiny,
	TriState hiddenAbility,
	int minPerfectIvs,
	int perfectIvStats,
	TriState eggMoves
) {
	/** Quantidade de atributos (HP, Ataque, Defesa, Atq. Esp., Def. Esp., Velocidade). */
	public static final int STAT_COUNT = 6;
	private static final int ALL_STATS = (1 << STAT_COUNT) - 1;

	public static final EggFilterConfig DEFAULT = new EggFilterConfig(Mode.MATCH_ALL, "", TriState.ANY, TriState.ANY,
		0, 0, TriState.ANY);

	public static final Codec<EggFilterConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
		Mode.CODEC.optionalFieldOf("mode", Mode.MATCH_ALL).forGetter(EggFilterConfig::mode),
		Codec.STRING.optionalFieldOf("nature", "").forGetter(EggFilterConfig::nature),
		TriState.CODEC.optionalFieldOf("shiny", TriState.ANY).forGetter(EggFilterConfig::shiny),
		TriState.CODEC.optionalFieldOf("hidden_ability", TriState.ANY).forGetter(EggFilterConfig::hiddenAbility),
		Codec.INT.optionalFieldOf("min_perfect_ivs", 0).forGetter(EggFilterConfig::minPerfectIvs),
		Codec.INT.optionalFieldOf("perfect_iv_stats", 0).forGetter(EggFilterConfig::perfectIvStats),
		TriState.CODEC.optionalFieldOf("egg_moves", TriState.ANY).forGetter(EggFilterConfig::eggMoves)
	).apply(i, EggFilterConfig::new));

	public static final StreamCodec<ByteBuf, EggFilterConfig> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

	/** Limpa valores vindos da rede / NBT. */
	public EggFilterConfig sanitized() {
		return new EggFilterConfig(mode == null ? Mode.MATCH_ALL : mode,
			nature == null ? "" : nature.toLowerCase(Locale.ROOT), shiny == null ? TriState.ANY : shiny,
			hiddenAbility == null ? TriState.ANY : hiddenAbility, Mth.clamp(minPerfectIvs, 0, 6),
			perfectIvStats & ALL_STATS, eggMoves == null ? TriState.ANY : eggMoves);
	}

	public EggFilterConfig withMode(Mode v) {
		return new EggFilterConfig(v, nature, shiny, hiddenAbility, minPerfectIvs, perfectIvStats, eggMoves);
	}

	public EggFilterConfig withNature(String v) {
		return new EggFilterConfig(mode, v, shiny, hiddenAbility, minPerfectIvs, perfectIvStats, eggMoves);
	}

	public EggFilterConfig withShiny(TriState v) {
		return new EggFilterConfig(mode, nature, v, hiddenAbility, minPerfectIvs, perfectIvStats, eggMoves);
	}

	public EggFilterConfig withHiddenAbility(TriState v) {
		return new EggFilterConfig(mode, nature, shiny, v, minPerfectIvs, perfectIvStats, eggMoves);
	}

	public EggFilterConfig withMinPerfectIvs(int v) {
		return new EggFilterConfig(mode, nature, shiny, hiddenAbility, v, perfectIvStats, eggMoves);
	}

	public EggFilterConfig withPerfectIvStats(int v) {
		return new EggFilterConfig(mode, nature, shiny, hiddenAbility, minPerfectIvs, v, eggMoves);
	}

	public EggFilterConfig withEggMoves(TriState v) {
		return new EggFilterConfig(mode, nature, shiny, hiddenAbility, minPerfectIvs, perfectIvStats, v);
	}

	/** Se o atributo {@code stat} (0 = HP ... 5 = Velocidade) precisa estar em 31. */
	public boolean requiresPerfectIv(int stat) {
		return (perfectIvStats & (1 << stat)) != 0;
	}

	public EggFilterConfig togglePerfectIv(int stat) {
		return withPerfectIvStats(perfectIvStats ^ (1 << stat));
	}

	public boolean hasCriteria() {
		return !nature.isEmpty() || shiny != TriState.ANY || hiddenAbility != TriState.ANY || minPerfectIvs > 0
			|| perfectIvStats != 0 || eggMoves != TriState.ANY;
	}

	public Compiled compile() {
		return new Compiled(this);
	}

	/** Versão "compilada" (regex prontas) usada pelos testes do Create, que rodam muitas vezes por tick. */
	public static final class Compiled {
		private final Mode mode;
		private final List<Predicate<EggData>> criteria = new ArrayList<>();

		private Compiled(EggFilterConfig config) {
			EggFilterConfig c = config.sanitized();
			mode = c.mode();

			if (!c.nature().isEmpty()) {
				String nature = c.nature();
				criteria.add(d -> nature.equals(d.nature()));
			}
			if (c.shiny() != TriState.ANY) {
				TriState s = c.shiny();
				criteria.add(d -> s.test(d.shiny()));
			}
			if (c.hiddenAbility() != TriState.ANY) {
				TriState s = c.hiddenAbility();
				criteria.add(d -> s.test(d.hiddenAbility()));
			}
			if (c.minPerfectIvs() > 0) {
				int min = c.minPerfectIvs();
				criteria.add(d -> d.perfectIvCount() >= min);
			}
			if (c.perfectIvStats() != 0) {
				int stats = c.perfectIvStats();
				criteria.add(d -> {
					if (d.ivs() == null)
						return false;
					for (int stat = 0; stat < STAT_COUNT; stat++)
						if ((stats & (1 << stat)) != 0 && d.ivs()[stat] < 31)
							return false;
					return true;
				});
			}
			if (c.eggMoves() != TriState.ANY) {
				TriState s = c.eggMoves();
				criteria.add(d -> s.test(d.moves() == null ? null : !d.moves().isEmpty()));
			}
		}

		public boolean test(ItemStack stack, boolean allowDecrypt) {
			var data = EggReader.read(stack, allowDecrypt);
			if (criteria.isEmpty()) {
				// Sem critérios: "é um ovo Pokémon?"
				boolean egg = data.isPresent();
				return mode == Mode.DENY ? !egg : egg;
			}
			if (data.isEmpty())
				return mode == Mode.DENY;

			EggData d = data.get();
			return switch (mode) {
				case MATCH_ANY -> criteria.stream().anyMatch(p -> p.test(d));
				case MATCH_ALL -> criteria.stream().allMatch(p -> p.test(d));
				case DENY -> criteria.stream().noneMatch(p -> p.test(d));
			};
		}
	}

	public enum Mode implements StringRepresentable {
		/** Passa se QUALQUER critério bater (Create: "Lista de permissões (qualquer)"). */
		MATCH_ANY("match_any"),
		/** Passa se TODOS os critérios baterem (Create: "Lista de permissões (todos)"). */
		MATCH_ALL("match_all"),
		/** Bloqueia ovos que batem em qualquer critério (Create: "Lista de bloqueio"). */
		DENY("deny");

		public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
		private final String name;

		Mode(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return name;
		}
	}

	public enum TriState implements StringRepresentable {
		ANY("any"), YES("yes"), NO("no");

		public static final Codec<TriState> CODEC = StringRepresentable.fromEnum(TriState::values);
		private final String name;

		TriState(String name) {
			this.name = name;
		}

		/** {@code null} (desconhecido) nunca satisfaz SIM nem NÃO. */
		public boolean test(Boolean value) {
			return switch (this) {
				case ANY -> true;
				case YES -> Boolean.TRUE.equals(value);
				case NO -> Boolean.FALSE.equals(value);
			};
		}

		@Override
		public String getSerializedName() {
			return name;
		}
	}
}
