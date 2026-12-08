package com.cobbleeggfilter.egg;

import java.util.List;

import org.jetbrains.annotations.Nullable;

/**
 * Tudo o que conseguimos extrair de um ovo do Cobbreeding.
 * <p>
 * Campos {@code null} significam "desconhecido": ou o ovo não tem a informação (ovo aleatório),
 * ou ela está criptografada e não estamos no servidor (só o servidor tem a chave AES).
 *
 * @param species       espécie normalizada (minúsculas, só [a-z0-9]), ex.: {@code eevee}, {@code mrmime}
 * @param form          id showdown da forma (ex.: {@code alola}); {@code null} para a forma normal
 * @param primaryType   tipo primário, do id do item ({@code cobbreeding:water_steel_pokemon_egg})
 * @param secondaryType tipo secundário, idem
 * @param decoded       {@code true} se as propriedades completas do Pokémon foram lidas
 * @param shiny         se o Pokémon vai nascer shiny
 * @param nature        natureza sem namespace, ex.: {@code adamant}
 * @param ability       nome da habilidade, ex.: {@code intimidate}
 * @param hiddenAbility se a habilidade é a habilidade oculta da espécie/forma
 * @param ivs           IVs na ordem HP, Ataque, Defesa, Atq. Esp., Def. Esp., Velocidade
 * @param moves         movimentos herdados (egg moves)
 * @param pokeball      pokébola herdada, ex.: {@code cobblemon:poke_ball}
 */
public record EggData(
	@Nullable String species,
	@Nullable String form,
	@Nullable String primaryType,
	@Nullable String secondaryType,
	boolean decoded,
	@Nullable Boolean shiny,
	@Nullable String nature,
	@Nullable String ability,
	@Nullable Boolean hiddenAbility,
	@Nullable int[] ivs,
	@Nullable List<String> moves,
	@Nullable String pokeball
) {
	public static final String[] IV_NAMES = { "hp", "atk", "def", "spa", "spd", "spe" };

	/** Quantos IVs estão em 31, ou -1 se desconhecido. */
	public int perfectIvCount() {
		if (ivs == null)
			return -1;
		int count = 0;
		for (int iv : ivs)
			if (iv >= 31)
				count++;
		return count;
	}

	/** Soma dos IVs, ou -1 se desconhecido. */
	public int ivTotal() {
		if (ivs == null)
			return -1;
		int total = 0;
		for (int iv : ivs)
			total += iv;
		return total;
	}
}
