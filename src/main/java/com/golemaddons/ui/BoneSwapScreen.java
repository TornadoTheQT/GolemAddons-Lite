package com.golemaddons.ui;

import com.golemaddons.combat.BonemerangHud;
import com.golemaddons.config.GolemConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Bonemerang HUD: which items count, and where the HUD sits. */
final class BoneSwapScreen extends EditorScreen {
	private static final int ROW = 20;

	private int hintY;

	BoneSwapScreen(Screen parent) {
		super(Component.translatable("golemaddons.boneswap.title"), parent);
	}

	@Override
	protected void build() {
		GolemConfig.BoneSwap b = working.boneSwap;
		int panelW = maxContentWidth(400);
		int inner = panelW - 2 * PANEL_PAD - 2;
		int half = (inner - GAP * 2) / 2;
		int px = (width - panelW) / 2;
		int ix = px + PANEL_PAD + 2;
		int rx = ix + inner - half;
		int h = PANEL_LABEL + 2 + (ROW + 4) * 2 + PANEL_PAD;
		int y = centeredTop(h + 14);
		panels.add(new Panel(px, y, panelW, h, Component.translatable("golemaddons.boneswap.panel")));
		int rowY = y + PANEL_LABEL + 2;
		addRenderableWidget(GolemCycle.onOffBuilder(b.enabled).create(ix, rowY, half, ROW, Component.translatable("golemaddons.boneswap.enabled"),
				(w, v) -> b.enabled = v));
		addRenderableWidget(GolemCycle.onOffBuilder(b.showWhenNone)
				.withTooltip(v -> Tooltip.create(Component.translatable("golemaddons.boneswap.show_none.tooltip")))
				.create(rx, rowY, half, ROW, Component.translatable("golemaddons.boneswap.show_none"), (w, v) -> b.showWhenNone = v));
		rowY += ROW + 4;
		GolemEditBox name = addRenderableWidget(new GolemEditBox(font, ix, rowY, half, ROW, Component.translatable("golemaddons.boneswap.item")));
		name.setMaxLength(48);
		name.setValue(b.itemName);
		name.setTooltip(Tooltip.create(Component.translatable("golemaddons.boneswap.item.tooltip")));
		name.setResponder(v -> b.itemName = v);
		addRenderableWidget(GolemButton.builder(Component.translatable("golemaddons.afk.edit_hud"), w -> editHud())
				.bounds(rx, rowY, half, ROW).build());
		hintY = y + h + 4;
		addFooter(saveButton(), cancelButton());
	}

	private void editHud() {
		Component sample = BonemerangHud.text(2, 3);
		minecraft.setScreen(new HudEditScreen(self(), Component.translatable("golemaddons.boneswap.title"), working.boneSwap.hud,
				new GolemConfig.BoneSwap().hud, f -> BonemerangHud.size(f, sample), (g, x, y, scale) -> BonemerangHud.draw(g, font, x, y, scale, sample, false)));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, Component.translatable("golemaddons.boneswap.hint"), width / 2, hintY, UiText.DARK_GRAY);
	}
}
