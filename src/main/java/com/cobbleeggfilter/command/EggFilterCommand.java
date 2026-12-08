package com.cobbleeggfilter.command;

import java.util.Arrays;
import java.util.Optional;

import com.cobbleeggfilter.egg.EggData;
import com.cobbleeggfilter.egg.EggReader;
import com.cobbleeggfilter.filter.EggFilterItem;
import com.cobbleeggfilter.filter.EggFilterText;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.simibubi.create.content.logistics.filter.FilterItemStack;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /eggfilter inspect}: mostra tudo o que o mod consegue extrair do ovo na mão principal (inclusive os dados
 * criptografados) e, se houver um Filtro de Ovos na outra mão, se o ovo passa nele.
 * <p>
 * Requer permissão de operador (nível 2), porque revela informação que a criptografia do Cobbreeding esconde.
 */
public final class EggFilterCommand {
	private EggFilterCommand() {
	}

	public static void register(RegisterCommandsEvent event) {
		register(event.getDispatcher());
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("eggfilter")
			.requires(s -> s.hasPermission(2))
			.then(Commands.literal("inspect").executes(ctx -> inspect(ctx.getSource()))));
	}

	private static int inspect(CommandSourceStack source) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		ItemStack egg = player.getMainHandItem();
		Optional<EggData> read = EggReader.read(egg, true);
		if (read.isEmpty()) {
			source.sendFailure(EggFilterText.tr("command.not_an_egg"));
			return 0;
		}
		EggData d = read.get();

		source.sendSuccess(() -> EggFilterText.tr("command.header").withStyle(ChatFormatting.GOLD), false);
		for (TypedDataComponent<?> component : egg.getComponents()) {
			String key = String.valueOf(component.type());
			if (key.contains("cobbreeding")) {
				String value = String.valueOf(component.value());
				if (value.length() > 60)
					value = value.substring(0, 57) + "...";
				String shown = value;
				source.sendSuccess(() -> Component.literal("  " + key + " = " + shown).withStyle(ChatFormatting.DARK_GRAY),
					false);
			}
		}

		line(source, "species", d.species() + (d.form() != null ? " (" + d.form() + ")" : ""));
		line(source, "type", d.primaryType() == null ? null
			: d.primaryType() + (d.secondaryType() != null ? " / " + d.secondaryType() : ""));
		line(source, "decoded", String.valueOf(d.decoded()));
		line(source, "shiny", d.shiny());
		line(source, "nature", d.nature());
		line(source, "ability", d.ability() == null ? null
			: d.ability() + (Boolean.TRUE.equals(d.hiddenAbility()) ? " (HA)" : ""));
		line(source, "ivs", d.ivs() == null ? null
			: Arrays.toString(d.ivs()) + " -> 31x" + d.perfectIvCount() + ", total " + d.ivTotal());
		line(source, "egg_moves", d.moves());
		line(source, "pokeball", d.pokeball());

		ItemStack filter = player.getOffhandItem();
		if (filter.getItem() instanceof EggFilterItem) {
			boolean passes = FilterItemStack.of(filter.copy()).test(player.level(), egg);
			MutableComponent result = EggFilterText.tr(passes ? "command.passes" : "command.blocked")
				.withStyle(passes ? ChatFormatting.GREEN : ChatFormatting.RED);
			source.sendSuccess(() -> result, false);
		}
		return 1;
	}

	private static void line(CommandSourceStack source, String key, Object value) {
		Component v = value == null ? EggFilterText.tr("command.unknown").withStyle(ChatFormatting.DARK_GRAY)
			: Component.literal(String.valueOf(value)).withStyle(ChatFormatting.WHITE);
		source.sendSuccess(() -> Component.literal("  ")
			.append(EggFilterText.tr("command.field." + key).withStyle(ChatFormatting.GRAY))
			.append(": ")
			.append(v), false);
	}
}
