package com.cobbleeggfilter.egg;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import com.cobbleeggfilter.CobbleEggFilter;
import com.cobblemon.mod.common.api.abilities.PotentialAbility;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.stats.Stat;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.IVs;
import com.cobblemon.mod.common.pokemon.Species;
import com.cobblemon.mod.common.pokemon.abilities.HiddenAbility;

import ludichat.cobbreeding.EggUtilities;
import ludichat.cobbreeding.PokemonEgg;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Lê os dados dos ovos do Cobbreeding (2.4.x).
 * <p>
 * Componentes de dados que o Cobbreeding grava no ovo:
 * <ul>
 * <li>id do item: {@code cobbreeding:<tipo1>[_<tipo2>]_pokemon_egg}, {@code cobbreeding:manaphy_egg}
 * ou {@code cobbreeding:pokemon_egg} (ovo aleatório) — sempre legível;</li>
 * <li>{@code cobbreeding:name} — "espécie" ou "espécie Forma", sempre legível;</li>
 * <li>{@code cobbreeding:timer}/{@code second}/{@code version} — tempo de choco e versão;</li>
 * <li>{@code cobbreeding:pokemon_properties} — PokemonProperties em texto puro
 * (quando {@code eggEncryptionEnabled=false});</li>
 * <li>{@code cobbreeding:egg_info} — as mesmas PokemonProperties criptografadas em AES/CBC e Base64
 * (quando {@code eggEncryptionEnabled=true}, que é o caso do modpack). A chave fica em
 * {@code config/cobbreeding/encryption} no servidor.</li>
 * </ul>
 * As propriedades guardadas são: species, form, ivs, nature, moves (egg moves), ability, pokeball, shiny,
 * alpha e as features herdadas.
 */
public final class EggReader {
	private static final String EGG_SUFFIX = "_pokemon_egg";
	private static final int CACHE_SIZE = 2048;

	/** Resultado decodificado das PokemonProperties, guardado em cache pela string crua do componente. */
	private record Decoded(@Nullable String species, @Nullable String form, @Nullable Boolean shiny,
		@Nullable String nature, @Nullable String ability, @Nullable Boolean hiddenAbility, @Nullable int[] ivs,
		@Nullable List<String> moves, @Nullable String pokeball) {
	}

	private static final Decoded FAILED = new Decoded(null, null, null, null, null, null, null, null, null);

	private static final Map<String, Decoded> CACHE = new LinkedHashMap<>(256, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Decoded> eldest) {
			return size() > CACHE_SIZE;
		}
	};

	private EggReader() {
	}

	public static boolean isPokemonEgg(ItemStack stack) {
		return !stack.isEmpty() && stack.getItem() instanceof PokemonEgg;
	}

	/**
	 * Só o servidor pode descriptografar o {@code egg_info}: no cliente (multiplayer) o Cobbreeding geraria uma
	 * chave nova e errada. Em singleplayer o servidor integrado também passa por aqui com {@code level} do servidor.
	 */
	public static boolean canDecrypt(@Nullable Level level) {
		if (level != null)
			return !level.isClientSide();
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		return server != null && server.isSameThread();
	}

	public static Optional<EggData> read(ItemStack stack, boolean allowDecrypt) {
		if (!isPokemonEgg(stack))
			return Optional.empty();

		// 1) Tipos pelo id do item
		String primaryType = null;
		String secondaryType = null;
		ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
		String path = itemId.getPath();
		if (path.equals("manaphy_egg")) {
			primaryType = "water";
		} else if (path.endsWith(EGG_SUFFIX) && path.length() > EGG_SUFFIX.length()) {
			String[] types = path.substring(0, path.length() - EGG_SUFFIX.length()).split("_");
			primaryType = types[0];
			if (types.length > 1)
				secondaryType = types[1];
		}

		// 2) Espécie/forma em texto puro
		String species = null;
		String form = null;
		String name = stack.get(PokemonEgg.Companion.getNAME());
		if (name != null && !name.isBlank()) {
			String[] parts = name.trim().split(" ", 2);
			species = normalizeSpecies(parts[0]);
			if (parts.length > 1)
				form = parts[1].trim().toLowerCase(Locale.ROOT);
		}

		// 3) Propriedades completas (texto puro ou criptografadas)
		Decoded decoded = null;
		String plain = stack.get(PokemonEgg.Companion.getPOKEMON_PROPERTIES());
		if (plain != null && !plain.isBlank()) {
			decoded = decodeCached("P|" + plain, () -> PokemonProperties.Companion.parse(plain));
		} else if (allowDecrypt) {
			String encrypted = stack.get(PokemonEgg.Companion.getEGG_INFO());
			if (encrypted != null && !encrypted.isBlank()) {
				decoded = decodeCached("E|" + encrypted, () -> EggUtilities.decrypt(encrypted));
				if (decoded != FAILED && !matchesName(decoded, species)) {
					// AES/CBC sem padding não acusa chave errada: devolve lixo. Se a espécie descriptografada não
					// bate com cobbreeding:name, o ovo foi criptografado com outra chave (config/cobbreeding/encryption
					// apagado ou trocado). Tratamos tudo como desconhecido em vez de confiar no lixo.
					warnWrongKeyOnce(species, decoded.species());
					decoded = null;
				}
			}
		}

		if (decoded == null || decoded == FAILED)
			return Optional.of(new EggData(species, form, primaryType, secondaryType, false, null, null, null, null,
				null, null, null));

		if (decoded.species() != null)
			species = decoded.species();
		if (decoded.form() != null)
			form = decoded.form();

		return Optional.of(new EggData(species, form, primaryType, secondaryType, true, decoded.shiny(),
			decoded.nature(), decoded.ability(), decoded.hiddenAbility(), decoded.ivs(), decoded.moves(),
			decoded.pokeball()));
	}

	private static volatile boolean warnedWrongKey;

	/** Sem cobbreeding:name (ovo aleatório) não há como conferir; aí basta a espécie ser válida. */
	private static boolean matchesName(Decoded decoded, @Nullable String nameSpecies) {
		if (decoded.species() == null || findSpecies(decoded.species()) == null)
			return false;
		return nameSpecies == null || nameSpecies.equals(decoded.species());
	}

	private static void warnWrongKeyOnce(@Nullable String expected, @Nullable String got) {
		if (warnedWrongKey)
			return;
		warnedWrongKey = true;
		CobbleEggFilter.LOGGER.warn("Ovo do Cobbreeding com dados criptografados que não batem com a espécie do item "
			+ "(esperado '{}', veio '{}'). A chave em config/cobbreeding/encryption provavelmente mudou desde que o "
			+ "ovo foi criado. Esses ovos serão tratados como ilegíveis pelo filtro.", expected, got);
	}

	public static void clearCache() {
		synchronized (CACHE) {
			CACHE.clear();
		}
	}

	private interface PropsSupplier {
		@Nullable
		PokemonProperties get() throws Exception;
	}

	private static Decoded decodeCached(String key, PropsSupplier supplier) {
		synchronized (CACHE) {
			Decoded cached = CACHE.get(key);
			if (cached != null)
				return cached;
		}
		Decoded decoded;
		try {
			PokemonProperties props = supplier.get();
			decoded = props == null ? FAILED : decode(props);
		} catch (Throwable t) {
			CobbleEggFilter.LOGGER.debug("Não foi possível ler as propriedades de um ovo", t);
			decoded = FAILED;
		}
		synchronized (CACHE) {
			CACHE.put(key, decoded);
		}
		return decoded;
	}

	private static Decoded decode(PokemonProperties props) {
		String rawSpecies = props.getSpecies();
		String species = rawSpecies == null ? null : normalizeSpecies(rawSpecies);
		String form = blankToNull(props.getForm());

		String nature = props.getNature();
		if (nature != null)
			nature = stripNamespace(nature).toLowerCase(Locale.ROOT);

		String ability = blankToNull(props.getAbility());
		Boolean hidden = ability == null ? null : isHiddenAbility(rawSpecies, form, ability);

		int[] ivs = null;
		IVs propIvs = props.getIvs();
		if (propIvs != null) {
			Stat[] stats = { Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE,
				Stats.SPEED };
			ivs = new int[stats.length];
			boolean any = false;
			for (int i = 0; i < stats.length; i++) {
				Integer value = propIvs.get(stats[i]);
				if (value != null) {
					ivs[i] = value;
					any = true;
				}
			}
			if (!any)
				ivs = null;
		}

		List<String> moves = props.getMoves() == null ? List.of() : List.copyOf(new ArrayList<>(props.getMoves()));

		// Sem "shiny" nas propriedades o ovo não é shiny garantido: tratamos como não shiny.
		Boolean shiny = props.getShiny() == null ? Boolean.FALSE : props.getShiny();

		return new Decoded(species, form, shiny, nature, ability, hidden, ivs, moves, blankToNull(props.getPokeball()));
	}

	@Nullable
	private static Boolean isHiddenAbility(@Nullable String rawSpecies, @Nullable String form, String ability) {
		FormData formData = findForm(rawSpecies, form);
		if (formData == null)
			return null;
		String wanted = normalizeId(ability);
		for (PotentialAbility potential : formData.getAbilities()) {
			if (normalizeId(potential.getTemplate().getName()).equals(wanted))
				return potential instanceof HiddenAbility;
		}
		return false;
	}

	@Nullable
	public static Species findSpecies(@Nullable String rawSpecies) {
		if (rawSpecies == null || rawSpecies.isBlank())
			return null;
		try {
			if (rawSpecies.contains(":")) {
				ResourceLocation id = ResourceLocation.tryParse(rawSpecies.toLowerCase(Locale.ROOT));
				return id == null ? null : PokemonSpecies.getByIdentifier(id);
			}
			return PokemonSpecies.getByName(rawSpecies.toLowerCase(Locale.ROOT));
		} catch (Throwable t) {
			return null;
		}
	}

	@Nullable
	private static FormData findForm(@Nullable String rawSpecies, @Nullable String form) {
		Species species = findSpecies(rawSpecies);
		if (species == null)
			return null;
		if (form != null) {
			FormData byId = species.getFormByShowdownId(form);
			if (byId != null)
				return byId;
		}
		return species.getStandardForm();
	}

	/** "Mr. Mime" -> "mrmime", "cobblemon:eevee" -> "eevee" */
	public static String normalizeSpecies(String raw) {
		return normalizeId(stripNamespace(raw));
	}

	public static String normalizeId(String raw) {
		StringBuilder sb = new StringBuilder(raw.length());
		for (char c : raw.toLowerCase(Locale.ROOT).toCharArray())
			if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9'))
				sb.append(c);
		return sb.toString();
	}

	private static String stripNamespace(String raw) {
		int i = raw.indexOf(':');
		return i >= 0 ? raw.substring(i + 1) : raw;
	}

	@Nullable
	private static String blankToNull(@Nullable String s) {
		return s == null || s.isBlank() ? null : s;
	}
}
