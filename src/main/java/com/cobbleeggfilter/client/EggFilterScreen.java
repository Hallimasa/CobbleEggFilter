package com.cobbleeggfilter.client;

import static com.cobbleeggfilter.filter.EggFilterLayout.BODY;
import static com.cobbleeggfilter.filter.EggFilterLayout.FOOTER;
import static com.cobbleeggfilter.filter.EggFilterLayout.HEADER;
import static com.cobbleeggfilter.filter.EggFilterLayout.HEIGHT;
import static com.cobbleeggfilter.filter.EggFilterLayout.INVENTORY_GAP;
import static com.cobbleeggfilter.filter.EggFilterLayout.PLAYER_INVENTORY_HEIGHT;
import static com.cobbleeggfilter.filter.EggFilterLayout.PLAYER_INVENTORY_WIDTH;
import static com.cobbleeggfilter.filter.EggFilterLayout.WIDTH;
import static com.cobbleeggfilter.filter.EggFilterLayout.WINDOW_X_OFFSET;
import static com.cobbleeggfilter.filter.EggFilterLayout.WINDOW_Y_OFFSET;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntConsumer;

import com.cobbleeggfilter.filter.EggFilterConfig;
import com.cobbleeggfilter.filter.EggFilterConfig.Mode;
import com.cobbleeggfilter.filter.EggFilterConfig.TriState;
import com.cobbleeggfilter.filter.EggFilterMenu;
import com.cobbleeggfilter.filter.EggFilterText;
import com.cobbleeggfilter.network.EggFilterConfigPayload;
import com.cobblemon.mod.common.api.pokemon.Natures;
import com.cobblemon.mod.common.pokemon.Nature;
import com.google.common.collect.ImmutableList;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import com.simibubi.create.foundation.gui.widget.IconButton;
import com.simibubi.create.foundation.gui.widget.Label;
import com.simibubi.create.foundation.gui.widget.ScrollInput;
import com.simibubi.create.foundation.gui.widget.SelectionScrollInput;

import ludichat.cobbreeding.PokemonEgg;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela do Filtro de Ovos.
 * <p>
 * O fundo é montado em tempo de execução com pedaços da textura do Filtro de Atributos do próprio Create
 * ({@code create:textures/gui/filters.png}): a textura é lida do jar do Create instalado, nada é copiado para este
 * mod (os assets do Create são "All Rights Reserved").
 */
public class EggFilterScreen extends AbstractSimiContainerScreen<EggFilterMenu> {
	private static final ResourceLocation CREATE_FILTERS =
		ResourceLocation.fromNamespaceAndPath("create", "textures/gui/filters.png");

	// Recortes da textura do Filtro de Atributos (origem em v=99, 241px de largura)
	private static final int TEX_WIDTH = 241;
	private static final int TEX_HEADER_V = 99;
	private static final int TEX_BODY_TOP_V = 114;
	private static final int TEX_BODY_FILL_V = 115;
	private static final int TEX_BODY_FILL_H = 8;
	private static final int TEX_BODY_BOTTOM_V = 153;
	private static final int TEX_FOOTER_V = 154;
	// Esticamento horizontal: [0,100) fixo, [100,200) repetido, [200,241) fixo
	private static final int TEX_LEFT_W = 100;
	private static final int TEX_MID_U = 100;
	private static final int TEX_MID_W = 100;
	private static final int TEX_RIGHT_U = 200;
	private static final int TEX_RIGHT_W = TEX_WIDTH - TEX_RIGHT_U;

	// Campo escuro, com as mesmas cores do seletor de atributos do Create
	private static final int FIELD_H = 18;
	private static final int FIELD_DARK = 0xFF373737;
	private static final int FIELD_FILL = 0xFF8B8B8B;
	private static final int FIELD_STRIPE = 0xFFA3A3A3;
	private static final int FIELD_LIGHT = 0xFFFFFFFF;

	// Layout dos campos (relativo a leftPos/topPos)
	private static final int MARGIN = 10;
	private static final int FULL_W = WIDTH - 30;
	private static final int COL_W = (FULL_W - 3) / 2;
	private static final int COL2_X = MARGIN + COL_W + 3;
	private static final int ROW_1 = HEADER + 6;
	private static final int ROW_2 = ROW_1 + 22;
	private static final int ROW_3 = ROW_2 + 22;

	private static final int STAT_GAP = 2;

	private static final int TITLE_COLOR = 0x592424;
	private static final int LABEL_COLOR = 0xFFFFFF;

	private final List<String> natureIds = new ArrayList<>();
	private final List<ItemStack> eggIcons = new ArrayList<>();

	private IconButton matchAny;
	private IconButton matchAll;
	private IconButton deny;
	private List<Rect2i> extraAreas = List.of();
	private boolean pendingRebuild;

	public EggFilterScreen(EggFilterMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
	}

	private int footerY() {
		return topPos + HEADER + BODY;
	}

	@Override
	protected void init() {
		setWindowOffset(WINDOW_X_OFFSET, WINDOW_Y_OFFSET);
		setWindowSize(Math.max(WIDTH, PLAYER_INVENTORY_WIDTH), HEIGHT + INVENTORY_GAP + PLAYER_INVENTORY_HEIGHT);
		super.init();

		int x = leftPos;
		int y = topPos;
		EggFilterConfig config = menu.config;

		collectOptions();

		// Natureza / Habilidade oculta
		List<Component> natureOptions = new ArrayList<>();
		natureOptions.add(EggFilterText.any());
		natureIds.forEach(id -> natureOptions.add(EggFilterText.nature(id)));
		selection(x + MARGIN, y + ROW_1, "nature", natureOptions, indexOf(natureIds, config.nature()),
			i -> update(menu.config.withNature(i == 0 ? "" : natureIds.get(i - 1))));
		triState(x + COL2_X, y + ROW_1, "hidden_ability", config.hiddenAbility(),
			s -> update(menu.config.withHiddenAbility(s)));

		// Shiny / Movimentos de ovo
		triState(x + MARGIN, y + ROW_2, "shiny", config.shiny(), s -> update(menu.config.withShiny(s)));
		triState(x + COL2_X, y + ROW_2, "egg_moves", config.eggMoves(), s -> update(menu.config.withEggMoves(s)));

		// IVs: quantos em 31 / quais atributos precisam estar em 31
		Label ivLabel = label(x + MARGIN, y + ROW_3);
		ScrollInput ivInput = new ScrollInput(x + MARGIN, y + ROW_3, COL_W, FIELD_H).withRange(0, 7)
			.format(i -> EggFilterText.labeled(EggFilterText.criterion("min_perfect_ivs"), EggFilterText.ivs(i)))
			.titled(EggFilterText.criterion("min_perfect_ivs"))
			.addHint(EggFilterText.tr("gui.min_perfect_ivs.hint"))
			.writingTo(ivLabel)
			.calling(i -> update(menu.config.withMinPerfectIvs(i)));
		ivInput.setState(config.minPerfectIvs());
		addRenderableWidget(ivInput);
		addRenderableWidget(ivLabel);

		int toggleW = (COL_W - (EggFilterConfig.STAT_COUNT - 1) * STAT_GAP) / EggFilterConfig.STAT_COUNT;
		int togglesX = x + COL2_X + (COL_W - EggFilterConfig.STAT_COUNT * toggleW
			- (EggFilterConfig.STAT_COUNT - 1) * STAT_GAP) / 2;
		for (int stat = 0; stat < EggFilterConfig.STAT_COUNT; stat++)
			addRenderableWidget(new IvStatToggle(togglesX + stat * (toggleW + STAT_GAP), y + ROW_3, toggleW, FIELD_H,
				stat, config.requiresPerfectIv(stat), s -> update(menu.config.togglePerfectIv(s))));

		// Modo (mesmos ícones e semântica do Filtro de Atributos)
		int by = footerY() + 6;
		matchAny = modeButton(x + 38, by, Mode.MATCH_ANY, AllIcons.I_WHITELIST_OR);
		matchAll = modeButton(x + 56, by, Mode.MATCH_ALL, AllIcons.I_WHITELIST_AND);
		deny = modeButton(x + 74, by, Mode.DENY, AllIcons.I_WHITELIST_NOT);
		updateModeButtons();

		IconButton reset = new IconButton(x + WIDTH - 62, by, AllIcons.I_TRASH);
		reset.withCallback(() -> {
			menu.clearContents();
			menu.sendClearPacket();
			// reconstruir os widgets no próximo tick, fora do tratamento do clique
			pendingRebuild = true;
		});
		reset.setToolTip(EggFilterText.tr("gui.reset"));
		addRenderableWidget(reset);

		IconButton confirm = new IconButton(x + WIDTH - 33, by, AllIcons.I_CONFIRM);
		confirm.withCallback(() -> minecraft.player.closeContainer());
		confirm.setToolTip(EggFilterText.tr("gui.confirm"));
		addRenderableWidget(confirm);

		extraAreas = ImmutableList.of(new Rect2i(x + WIDTH, y + HEIGHT - 40, 80, 48));
	}

	private void collectOptions() {
		natureIds.clear();
		List<Nature> natures = new ArrayList<>(Natures.all());
		natures.sort(Comparator.comparing(n -> n.getName().getPath()));
		for (Nature nature : natures)
			natureIds.add(nature.getName().getPath());

		eggIcons.clear();
		for (Item item : BuiltInRegistries.ITEM)
			if (item instanceof PokemonEgg)
				eggIcons.add(new ItemStack(item));
	}

	private static int indexOf(List<String> ids, String value) {
		int i = ids.indexOf(value);
		return i < 0 ? 0 : i + 1;
	}

	private Label label(int fieldX, int fieldY) {
		return new Label(fieldX + 5, fieldY + 5, Component.empty()).colored(LABEL_COLOR).withShadow();
	}

	private void selection(int fx, int fy, String criterion, List<Component> options, int state,
		IntConsumer onChange) {
		Label label = label(fx, fy);
		MutableComponent name = EggFilterText.criterion(criterion);
		Function<Integer, Component> formatter = i -> EggFilterText.labeled(name.copy(), options.get(i));
		ScrollInput input = new SelectionScrollInput(fx, fy, COL_W, FIELD_H).forOptions(options)
			.format(formatter)
			.titled(name.copy())
			.writingTo(label)
			.calling(onChange::accept);
		input.setState(state);
		// o input precisa vir antes do rótulo para receber a rolagem do mouse
		addRenderableWidget(input);
		addRenderableWidget(label);
	}

	private void triState(int fx, int fy, String criterion, TriState state,
		java.util.function.Consumer<TriState> onChange) {
		List<Component> options = new ArrayList<>();
		for (TriState s : TriState.values())
			options.add(EggFilterText.triState(s));
		selection(fx, fy, criterion, options, state.ordinal(), i -> onChange.accept(TriState.values()[i]));
	}

	private IconButton modeButton(int bx, int by, Mode mode, AllIcons icon) {
		IconButton button = new IconButton(bx, by, icon);
		button.withCallback(() -> update(menu.config.withMode(mode)));
		button.setToolTip(EggFilterText.mode(mode));
		button.getToolTip().add(EggFilterText.modeDescription(mode).withStyle(ChatFormatting.GRAY));
		addRenderableWidget(button);
		return button;
	}

	private void updateModeButtons() {
		Mode mode = menu.config.mode();
		matchAny.green = mode == Mode.MATCH_ANY;
		matchAll.green = mode == Mode.MATCH_ALL;
		deny.green = mode == Mode.DENY;
	}

	private void update(EggFilterConfig config) {
		menu.config = config;
		PacketDistributor.sendToServer(new EggFilterConfigPayload(config));
		updateModeButtons();
	}

	@Override
	protected void containerTick() {
		if (!ItemStack.matches(menu.player.getMainHandItem(), menu.contentHolder))
			menu.player.closeContainer();
		if (pendingRebuild) {
			pendingRebuild = false;
			rebuildWidgets();
		}
		super.containerTick();
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
		int x = leftPos;
		int y = topPos;

		renderPlayerInventory(graphics, getLeftOfCentered(PLAYER_INVENTORY_WIDTH), y + HEIGHT + INVENTORY_GAP);

		// Cabeçalho, corpo esticado (na vertical e na horizontal) e rodapé
		band(graphics, x, y, TEX_HEADER_V, HEADER);
		int bodyY = y + HEADER;
		band(graphics, x, bodyY, TEX_BODY_TOP_V, 1);
		for (int i = 0; i < (BODY - 2) / TEX_BODY_FILL_H; i++)
			band(graphics, x, bodyY + 1 + i * TEX_BODY_FILL_H, TEX_BODY_FILL_V, TEX_BODY_FILL_H);
		band(graphics, x, bodyY + BODY - 1, TEX_BODY_BOTTOM_V, 1);
		band(graphics, x, footerY(), TEX_FOOTER_V, FOOTER);

		graphics.drawString(font, title, x + (WIDTH - 8) / 2 - font.width(title) / 2, y + 4, TITLE_COLOR, false);

		// Campos
		for (int row : new int[] { ROW_1, ROW_2 }) {
			drawField(graphics, x + MARGIN, y + row, COL_W);
			drawField(graphics, x + COL2_X, y + row, COL_W);
		}
		drawField(graphics, x + MARGIN, y + ROW_3, COL_W);
		// à direita da linha 3 ficam os botões de atributo, que desenham o próprio fundo

		// Ícone de ovo (alternando entre os tipos) no slot decorativo do rodapé
		if (!eggIcons.isEmpty()) {
			int index = (int) ((System.currentTimeMillis() / 1000L) % eggIcons.size());
			graphics.renderItem(eggIcons.get(index), x + 16, footerY() + 7);
		}

		// Prévia grande do item, como nos filtros do Create
		GuiGameElement.of(menu.contentHolder)
			.<GuiGameElement.GuiRenderBuilder>at(x + WIDTH + 8, y + HEIGHT - 52, -200)
			.scale(4)
			.render(graphics);
	}

	/** Desenha uma faixa horizontal da textura com WIDTH de largura, repetindo as colunas do meio. */
	private void band(GuiGraphics graphics, int x, int y, int v, int height) {
		graphics.blit(CREATE_FILTERS, x, y, 0, v, TEX_LEFT_W, height);
		int stretch = WIDTH - TEX_LEFT_W - TEX_RIGHT_W;
		for (int done = 0; done < stretch; done += TEX_MID_W) {
			int segment = Math.min(TEX_MID_W, stretch - done);
			graphics.blit(CREATE_FILTERS, x + TEX_LEFT_W + done, y, TEX_MID_U, v, segment, height);
		}
		graphics.blit(CREATE_FILTERS, x + WIDTH - TEX_RIGHT_W, y, TEX_RIGHT_U, v, TEX_RIGHT_W, height);
	}

	/** Campo com bisel: borda escura em cima/esquerda, clara embaixo/direita, duas faixas claras dentro. */
	private void drawField(GuiGraphics graphics, int fx, int fy, int width) {
		graphics.fill(fx, fy, fx + width, fy + FIELD_H, FIELD_FILL);
		graphics.fill(fx + 1, fy + 2, fx + width - 1, fy + 4, FIELD_STRIPE);
		graphics.fill(fx + 1, fy + FIELD_H - 4, fx + width - 1, fy + FIELD_H - 2, FIELD_STRIPE);
		graphics.fill(fx, fy, fx + width, fy + 1, FIELD_DARK);
		graphics.fill(fx, fy, fx + 1, fy + FIELD_H - 1, FIELD_DARK);
		graphics.fill(fx, fy + FIELD_H - 1, fx + width, fy + FIELD_H, FIELD_LIGHT);
		graphics.fill(fx + width - 1, fy, fx + width, fy + FIELD_H, FIELD_LIGHT);
	}

	@Override
	public List<Rect2i> getExtraAreas() {
		return extraAreas;
	}
}
