package com.cobbleeggfilter.client;

import java.util.function.IntConsumer;

import com.cobbleeggfilter.filter.EggFilterText;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Botão liga/desliga de um atributo: "este IV precisa estar em 31". */
class IvStatToggle extends AbstractWidget {
	private static final int BORDER_DARK = 0xFF373737;
	private static final int BORDER_LIGHT = 0xFFFFFFFF;
	private static final int OFF_FILL = 0xFF8B8B8B;
	private static final int OFF_HOVER = 0xFF9C9C9C;
	private static final int ON_FILL = 0xFF4E8F3A;
	private static final int ON_HOVER = 0xFF5FA348;

	private final int stat;
	private final IntConsumer onToggle;
	private boolean on;

	IvStatToggle(int x, int y, int width, int height, int stat, boolean on, IntConsumer onToggle) {
		super(x, y, width, height, EggFilterText.statShort(stat));
		this.stat = stat;
		this.on = on;
		this.onToggle = onToggle;
		updateTooltip();
	}

	private void updateTooltip() {
		setTooltip(Tooltip.create(EggFilterText.tr("gui.perfect_iv_stat", EggFilterText.stat(stat))
			.append("\n")
			.append(EggFilterText.triState(on ? com.cobbleeggfilter.filter.EggFilterConfig.TriState.YES
				: com.cobbleeggfilter.filter.EggFilterConfig.TriState.NO))));
	}

	@Override
	public void onClick(double mouseX, double mouseY) {
		on = !on;
		updateTooltip();
		onToggle.accept(stat);
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		int x = getX();
		int y = getY();
		int x2 = x + width;
		int y2 = y + height;
		boolean hovered = isHoveredOrFocused();
		graphics.fill(x, y, x2, y2, on ? (hovered ? ON_HOVER : ON_FILL) : (hovered ? OFF_HOVER : OFF_FILL));
		// bisel igual aos campos da tela (invertido quando ligado, como um botão afundado)
		int topLeft = on ? BORDER_LIGHT : BORDER_DARK;
		int bottomRight = on ? BORDER_DARK : BORDER_LIGHT;
		graphics.fill(x, y, x2, y + 1, topLeft);
		graphics.fill(x, y, x + 1, y2 - 1, topLeft);
		graphics.fill(x, y2 - 1, x2, y2, bottomRight);
		graphics.fill(x2 - 1, y, x2, y2, bottomRight);

		Font font = Minecraft.getInstance().font;
		Component text = getMessage();
		graphics.drawString(font, text, x + (width - font.width(text) + 1) / 2, y + (height - 8) / 2,
			0xFFFFFF, true);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
