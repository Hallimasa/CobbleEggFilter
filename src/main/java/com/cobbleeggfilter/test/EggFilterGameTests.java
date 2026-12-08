package com.cobbleeggfilter.test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.spec.IvParameterSpec;

import com.cobbleeggfilter.CobbleEggFilter;
import com.cobbleeggfilter.ModRegistry;
import com.cobbleeggfilter.egg.EggData;
import com.cobbleeggfilter.egg.EggReader;
import com.cobbleeggfilter.filter.EggFilterConfig;
import com.cobbleeggfilter.filter.EggFilterConfig.Mode;
import com.cobbleeggfilter.filter.EggFilterConfig.TriState;
import com.cobbleeggfilter.filter.EggFilterItem;
import com.cobbleeggfilter.filter.EggFilterItemStack;
import com.cobbleeggfilter.filter.EggFilterMenu;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.simibubi.create.content.logistics.filter.FilterItemStack;

import ludichat.cobbreeding.EggUtilities;
import ludichat.cobbreeding.PokemonEgg;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes que rodam num servidor de verdade com Create + Cobblemon + Cobbreeding: {@code ./gradlew runGameTestServer}.
 * Só são registrados fora de produção.
 */
@GameTestHolder(CobbleEggFilter.MOD_ID)
@PrefixGameTestTemplate(false)
public class EggFilterGameTests {
	/** Eevee: Run Away / Adaptability, oculta = Anticipation. */
	private static final String EEVEE = "eevee shiny=true nature=modest ability=anticipation hp_iv=31 attack_iv=31 "
		+ "defence_iv=31 special_attack_iv=31 special_defence_iv=10 speed_iv=31 moves=wish,curse "
		+ "pokeball=cobblemon:great_ball";
	// Bits de EggFilterConfig.perfectIvStats
	private static final int HP = 1, ATTACK = 1 << 1, SPECIAL_DEFENCE = 1 << 4, SPEED = 1 << 5;

	private static final String MAGIKARP = "magikarp shiny=false nature=adamant ability=swiftswim hp_iv=0 "
		+ "attack_iv=0 defence_iv=0 special_attack_iv=0 special_defence_iv=0 speed_iv=0";

	private static ItemStack baseEgg(String properties) {
		return EggUtilities.getEggFromPokemonProperties(PokemonProperties.Companion.parse(properties), null);
	}

	/** Ovo como o modpack gera: só egg_info (AES), sem pokemon_properties. */
	private static ItemStack encryptedEgg(String properties) {
		ItemStack egg = baseEgg(properties);
		egg.remove(PokemonEgg.Companion.getPOKEMON_PROPERTIES());
		egg.set(PokemonEgg.Companion.getEGG_INFO(), EggUtilities.encrypt(PokemonProperties.Companion.parse(properties)));
		return egg;
	}

	/** Ovo com eggEncryptionEnabled=false. */
	private static ItemStack plainEgg(String properties) {
		ItemStack egg = baseEgg(properties);
		egg.remove(PokemonEgg.Companion.getEGG_INFO());
		egg.set(PokemonEgg.Companion.getPOKEMON_PROPERTIES(), PokemonProperties.Companion.parse(properties).asString(" "));
		return egg;
	}

	/** Ovo criptografado com uma chave AES diferente da do servidor (como se config/cobbreeding/encryption mudasse). */
	private static ItemStack wrongKeyEgg(String properties) throws Exception {
		ItemStack egg = baseEgg(properties);
		egg.remove(PokemonEgg.Companion.getPOKEMON_PROPERTIES());
		// Mesmo formato do Cobbreeding: asString(" ") em UTF-8, zeros até múltiplo de 16, AES/CBC/NoPadding, IV zero.
		byte[] text = PokemonProperties.Companion.parse(properties).asString(" ").getBytes(StandardCharsets.UTF_8);
		byte[] padded = Arrays.copyOf(text, (text.length + 15) / 16 * 16);
		KeyGenerator generator = KeyGenerator.getInstance("AES");
		generator.init(128);
		Cipher cipher = Cipher.getInstance("AES/CBC/NoPadding");
		cipher.init(Cipher.ENCRYPT_MODE, generator.generateKey(), new IvParameterSpec(new byte[16]));
		egg.set(PokemonEgg.Companion.getEGG_INFO(), Base64.getEncoder().encodeToString(cipher.doFinal(padded)));
		return egg;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition)
			helper.fail(message);
	}

	private static void assertEevee(GameTestHelper helper, EggData d, String label) {
		check(helper, d.decoded(), label + ": deveria decodificar");
		check(helper, "eevee".equals(d.species()), label + ": espécie = " + d.species());
		check(helper, "normal".equals(d.primaryType()), label + ": tipo = " + d.primaryType());
		check(helper, Boolean.TRUE.equals(d.shiny()), label + ": shiny = " + d.shiny());
		check(helper, "modest".equals(d.nature()), label + ": natureza = " + d.nature());
		check(helper, "anticipation".equalsIgnoreCase(d.ability()), label + ": habilidade = " + d.ability());
		check(helper, Boolean.TRUE.equals(d.hiddenAbility()), label + ": habilidade oculta = " + d.hiddenAbility());
		check(helper, d.perfectIvCount() == 5, label + ": IVs 31 = " + d.perfectIvCount());
		check(helper, d.moves() != null && d.moves().size() == 2, label + ": egg moves = " + d.moves());
	}

	@GameTest(template = "empty")
	public static void readsEncryptedEgg(GameTestHelper helper) {
		ItemStack egg = encryptedEgg(EEVEE);
		CobbleEggFilter.LOGGER.info("[teste] ovo criptografado: item={} componentes={}",
			BuiltInRegistries.ITEM.getKey(egg.getItem()), egg.getComponentsPatch());
		check(helper, egg.has(PokemonEgg.Companion.getEGG_INFO()), "o ovo deveria ter egg_info");

		EggData server = EggReader.read(egg, true).orElseThrow();
		assertEevee(helper, server, "servidor");

		// Do lado do cliente não há chave: só espécie e tipos ficam visíveis.
		EggData client = EggReader.read(egg, false).orElseThrow();
		check(helper, !client.decoded(), "cliente não deveria decodificar");
		check(helper, "eevee".equals(client.species()), "cliente: espécie = " + client.species());
		check(helper, "normal".equals(client.primaryType()), "cliente: tipo = " + client.primaryType());
		check(helper, client.shiny() == null, "cliente: shiny deveria ser desconhecido");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void rejectsEggFromAnotherKey(GameTestHelper helper) throws Exception {
		ItemStack egg = wrongKeyEgg(MAGIKARP);
		EggData d = EggReader.read(egg, true).orElseThrow();
		check(helper, !d.decoded(), "chave errada não deveria decodificar");
		check(helper, d.shiny() == null, "chave errada: shiny deveria ser desconhecido, veio " + d.shiny());
		check(helper, d.nature() == null, "chave errada: natureza deveria ser desconhecida, veio " + d.nature());
		check(helper, "magikarp".equals(d.species()), "chave errada: espécie (do nome) = " + d.species());

		// Antes da proteção, o lixo virava "não shiny" e passava num filtro "Shiny: Não".
		check(helper, !EggFilterConfig.DEFAULT.withShiny(TriState.NO).compile().test(egg, true),
			"filtro 'Shiny: Não' não deveria aceitar ovo ilegível");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void readsPlainEgg(GameTestHelper helper) {
		ItemStack egg = plainEgg(EEVEE);
		EggData client = EggReader.read(egg, false).orElseThrow();
		assertEevee(helper, client, "texto puro");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void filterCriteria(GameTestHelper helper) {
		ItemStack eevee = encryptedEgg(EEVEE);
		ItemStack magikarp = encryptedEgg(MAGIKARP);
		ItemStack chickenEgg = new ItemStack(Items.EGG);
		EggFilterConfig base = EggFilterConfig.DEFAULT;

		record Case(String name, EggFilterConfig config, ItemStack stack, boolean server, boolean expected) {
		}
		List<Case> cases = List.of(
			new Case("padrão aceita ovo pokémon", base, eevee, true, true),
			new Case("padrão recusa ovo de galinha", base, chickenEgg, true, false),
			new Case("natureza", base.withNature("modest"), eevee, true, true),
			new Case("natureza errada", base.withNature("adamant"), eevee, true, false),
			new Case("shiny sim", base.withShiny(TriState.YES), eevee, true, true),
			new Case("shiny não", base.withShiny(TriState.NO), eevee, true, false),
			new Case("magikarp não shiny", base.withShiny(TriState.NO), magikarp, true, true),
			new Case("habilidade oculta", base.withHiddenAbility(TriState.YES), eevee, true, true),
			new Case("sem habilidade oculta", base.withHiddenAbility(TriState.YES), magikarp, true, false),
			new Case("5 IVs perfeitos", base.withMinPerfectIvs(5), eevee, true, true),
			new Case("6 IVs perfeitos", base.withMinPerfectIvs(6), eevee, true, false),
			new Case("IV 31 em ataque e velocidade", base.withPerfectIvStats(ATTACK | SPEED), eevee, true, true),
			new Case("IV 31 em def. esp. (eevee tem 10)", base.withPerfectIvStats(SPECIAL_DEFENCE), eevee, true,
				false),
			new Case("IV 31 em ataque e def. esp.", base.withPerfectIvStats(ATTACK | SPECIAL_DEFENCE), eevee, true,
				false),
			new Case("IV 31 em PS no magikarp", base.withPerfectIvStats(HP), magikarp, true, false),
			new Case("5 IVs + ataque e velocidade", base.withMinPerfectIvs(5).withPerfectIvStats(ATTACK | SPEED), eevee,
				true, true),
			new Case("cliente: IV por atributo desconhecido", base.withPerfectIvStats(HP), eevee, false, false),
			new Case("egg moves", base.withEggMoves(TriState.YES), eevee, true, true),
			new Case("sem egg moves", base.withEggMoves(TriState.NO), magikarp, true, true),
			new Case("todos: modest + shiny", base.withNature("modest").withShiny(TriState.YES), eevee, true, true),
			new Case("todos: adamant + shiny", base.withNature("adamant").withShiny(TriState.YES), magikarp, true,
				false),
			new Case("qualquer: adamant ou shiny",
				base.withMode(Mode.MATCH_ANY).withNature("adamant").withShiny(TriState.YES), eevee, true, true),
			new Case("bloqueio: shiny bloqueado", base.withMode(Mode.DENY).withShiny(TriState.YES), eevee, true,
				false),
			new Case("bloqueio: não shiny passa", base.withMode(Mode.DENY).withShiny(TriState.YES), magikarp, true,
				true),
			new Case("bloqueio: item comum passa", base.withMode(Mode.DENY).withShiny(TriState.YES), chickenEgg,
				true, true),
			new Case("cliente: shiny desconhecido", base.withShiny(TriState.YES), eevee, false, false),
			new Case("cliente: natureza desconhecida", base.withNature("modest"), eevee, false, false),
			new Case("cliente: sem critérios aceita ovo", base, eevee, false, true));

		for (Case c : cases) {
			boolean result = c.config().compile().test(c.stack(), c.server());
			check(helper, result == c.expected(), "caso '" + c.name() + "': esperado " + c.expected() + ", veio " + result);
		}
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void menuReadsAndSavesConfig(GameTestHelper helper) {
		EggFilterConfig stored = EggFilterConfig.DEFAULT.withNature("calm").withMinPerfectIvs(4)
			.withMode(Mode.DENY);
		ItemStack filter = new ItemStack(ModRegistry.EGG_FILTER.get());
		filter.set(ModRegistry.EGG_FILTER_CONFIG.get(), stored);

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, filter);
		EggFilterMenu menu = EggFilterMenu.create(0, player.getInventory(), player.getMainHandItem());
		check(helper, stored.equals(menu.config), "menu deveria ler a config do item, veio " + menu.config);

		EggFilterConfig edited = stored.withShiny(TriState.YES).withPerfectIvStats(ATTACK | SPEED);
		menu.config = edited;
		menu.removed(player);
		check(helper, edited.equals(EggFilterItem.getConfig(player.getMainHandItem())),
			"ao fechar, a config deveria ser gravada no item");
		helper.succeed();
	}

	/** Como os filtros do Create: sem config, o filtro é tratado como um filtro de item comum. */
	@GameTest(template = "empty")
	public static void unconfiguredFilterActsLikeCreate(GameTestHelper helper) {
		ItemStack filter = new ItemStack(ModRegistry.EGG_FILTER.get());
		check(helper, !(FilterItemStack.of(filter.copy()) instanceof EggFilterItemStack),
			"filtro sem config não deveria virar EggFilterItemStack");
		check(helper, ((EggFilterItem) filter.getItem()).makeSummary(filter).isEmpty(),
			"filtro sem config não deveria ter resumo");
		check(helper, !((EggFilterItem) filter.getItem()).canCopyFromItem(filter), "não deveria copiar de filtro vazio");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void worksThroughCreateFilterApi(GameTestHelper helper) {
		ItemStack filter = new ItemStack(ModRegistry.EGG_FILTER.get());
		filter.set(ModRegistry.EGG_FILTER_CONFIG.get(), EggFilterConfig.DEFAULT.withShiny(TriState.YES));

		FilterItemStack wrapper = FilterItemStack.of(filter.copy());
		check(helper, wrapper instanceof EggFilterItemStack, "Create deveria usar o EggFilterItemStack, veio "
			+ wrapper.getClass().getName());
		check(helper, wrapper.test(helper.getLevel(), encryptedEgg(EEVEE)), "eevee shiny deveria passar");
		check(helper, !wrapper.test(helper.getLevel(), encryptedEgg(MAGIKARP)), "magikarp deveria ser barrado");
		helper.succeed();
	}
}
