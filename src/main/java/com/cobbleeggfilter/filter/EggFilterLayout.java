package com.cobbleeggfilter.filter;

/** Medidas da tela, compartilhadas entre o menu (posição dos slots) e a tela (desenho). */
public final class EggFilterLayout {
	/**
	 * O fundo do Filtro de Atributos do Create tem 241px; esticamos o meio para caber "Critério: valor" em duas
	 * colunas. A largura extra (WIDTH - 141) precisa ser par para manter o padrão xadrez da textura alinhado.
	 */
	public static final int WIDTH = 301;
	public static final int HEADER = 15;
	/** Corpo: 1px de sombra + 12 blocos de 8px + 1px de sombra. */
	public static final int BODY = 74;
	public static final int FOOTER = 30;
	public static final int HEIGHT = HEADER + BODY + FOOTER;

	public static final int WINDOW_X_OFFSET = -11;
	public static final int WINDOW_Y_OFFSET = 7;

	public static final int PLAYER_INVENTORY_WIDTH = 176;
	public static final int PLAYER_INVENTORY_HEIGHT = 108;
	public static final int INVENTORY_GAP = 4;

	/** Posição do primeiro slot do inventário do jogador, relativa a leftPos/topPos. */
	public static final int PLAYER_SLOTS_X = -WINDOW_X_OFFSET + (WIDTH - PLAYER_INVENTORY_WIDTH) / 2 + 8;
	public static final int PLAYER_SLOTS_Y = HEIGHT + INVENTORY_GAP + 18;

	private EggFilterLayout() {
	}
}
