package com.golemaddons.ui;

import com.golemaddons.combat.ScytheBeam;
import com.golemaddons.config.GolemConfig;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Glacial Scythe: hide the ice bolt's particles and how the line drawn in their place looks. */
final class ScytheScreen extends EditorScreen {
	private static final int ROW = 20;
	private int swatchX;
	private int swatchY;
	private int hintY;

	ScytheScreen(Screen parent) {
		super(Component.translatable("golemaddons.scythe.title"), parent);
	}

	@Override
	protected void build() {
		GolemConfig.Scythe c = working.scythe;
		int panelW = maxContentWidth(420);
		int inner = panelW - 2 * PANEL_PAD - 2;
		int half = (inner - GAP * 2) / 2;
		int px = (width - panelW) / 2;
		int ix = px + PANEL_PAD + 2;
		int rx = ix + inner - half;
		int mainH = PANEL_LABEL + 2 + 2 * (ROW + 4) + PANEL_PAD;
		int lineH = PANEL_LABEL + 2 + 2 * (ROW + 4) + (ROW + 4) + GolemSlider.HEIGHT + 3 + PANEL_PAD;
		int idsH = PANEL_LABEL + 2 + 2 * (ROW + 4) + PANEL_PAD;
		int y = centeredTop(mainH + lineH + idsH + 2 * PANEL_GAP + 14);

		panels.add(new Panel(px, y, panelW, mainH, Component.translatable("golemaddons.scythe.panel")));
		int rowY = y + PANEL_LABEL + 2;
		toggle(ix, rowY, half, "golemaddons.scythe.enabled", c.enabled, v -> c.enabled = v);
		toggle(rx, rowY, half, "golemaddons.scythe.hide", c.hideParticles, v -> c.hideParticles = v);
		rowY += ROW + 4;
		toggle(ix, rowY, half, "golemaddons.scythe.line", c.line, v -> c.line = v);
		toggle(rx, rowY, half, "golemaddons.scythe.others", c.othersLines, v -> c.othersLines = v);
		y += mainH + PANEL_GAP;

		panels.add(new Panel(px, y, panelW, lineH, Component.translatable("golemaddons.scythe.panel.line")));
		rowY = y + PANEL_LABEL + 2;
		toggle(ix, rowY, half, "golemaddons.scythe.walls", c.throughWalls, v -> c.throughWalls = v);
		toggle(rx, rowY, half, "golemaddons.scythe.fade", c.fade, v -> c.fade = v);
		rowY += ROW + 4;
		swatchX = ix;
		swatchY = rowY;
		GolemEditBox hex = addRenderableWidget(new GolemEditBox(font, ix + ROW + 2, rowY, half - ROW - 2, ROW, Component.translatable("golemaddons.scythe.color")));
		hex.setMaxLength(9);
		hex.setValue(TerminalsScreen.hexOf(c.lineColor));
		hex.setTooltip(Tooltip.create(Component.translatable("golemaddons.scythe.color.tooltip")));
		hex.setResponder(text -> {
			Integer v = TerminalsScreen.parseHex(text);
			if (v != null) c.lineColor = v | 0xFF000000;
		});
		addRenderableWidget(GolemButton.builder(Component.translatable("golemaddons.scythe.theme_color"), b -> {
			c.lineColor = com.golemaddons.theme.Themes.current().accent2() | 0xFF000000;
			hex.setValue(TerminalsScreen.hexOf(c.lineColor));
		}).tooltip(Tooltip.create(Component.translatable("golemaddons.scythe.theme_color.tooltip"))).bounds(rx, rowY, half, ROW).build());
		rowY += ROW + 4;
		slider(ix, rowY, half, "golemaddons.scythe.width", 1, 8, 0.5, 2.5, () -> c.lineWidth, v -> c.lineWidth = (float) v, "%.1f");
		slider(rx, rowY, half, "golemaddons.scythe.time", 100, 2000, 50, 350, () -> c.lineMs, v -> c.lineMs = (int) v, "%.0f ms");
		y += lineH + PANEL_GAP;

		panels.add(new Panel(px, y, panelW, idsH, Component.translatable("golemaddons.scythe.panel.ids")));
		rowY = y + PANEL_LABEL + 2;
		GolemEditBox ids = addRenderableWidget(new GolemEditBox(font, ix, rowY, inner, ROW, Component.translatable("golemaddons.scythe.ids")));
		ids.setMaxLength(GolemConfig.Scythe.MAX_IDS);
		ids.setValue(c.particles);
		ids.setTooltip(Tooltip.create(Component.translatable("golemaddons.scythe.ids.tooltip")));
		ids.setResponder(v -> c.particles = v);
		rowY += ROW + 4;
		addRenderableWidget(GolemButton.builder(Component.translatable("golemaddons.scythe.find"), b -> {
			save();
			minecraft.setScreen(null);
			ScytheBeam.startListening();
		}).tooltip(Tooltip.create(Component.translatable("golemaddons.scythe.find.tooltip"))).bounds(ix, rowY, inner, ROW).build());
		hintY = y + idsH + 4;
		addFooter(saveButton(), cancelButton());
	}

	private void toggle(int x, int y, int w, String key, boolean value, Consumer<Boolean> onChange) {
		addRenderableWidget(GolemCycle.onOffBuilder(value)
				.withTooltip(v -> Tooltip.create(Component.translatable(key + ".tooltip")))
				.create(x, y, w, ROW, Component.translatable(key), (b, v) -> onChange.accept(v)));
	}

	private void slider(int x, int y, int w, String key, double min, double max, double step, double def,
			java.util.function.DoubleSupplier get, java.util.function.DoubleConsumer set, String format) {
		GolemSlider s = addRenderableWidget(new GolemSlider(x, y, w, Component.translatable(key), min, max, step, def, get, set,
				v -> String.format(Locale.ROOT, format, v), UiText.ACCENT_2));
		s.setTooltip(Tooltip.create(Component.translatable(key + ".tooltip")));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.fill(swatchX, swatchY, swatchX + ROW, swatchY + ROW, UiText.SURFACE);
		graphics.fill(swatchX + 3, swatchY + 3, swatchX + ROW - 3, swatchY + ROW - 3, working.scythe.lineColor | 0xFF000000);
		graphics.outline(swatchX, swatchY, ROW, ROW, 0x40FFFFFF);
		graphics.centeredText(font, Component.translatable("golemaddons.scythe.hint"), width / 2, hintY, UiText.DARK_GRAY);
	}
}
