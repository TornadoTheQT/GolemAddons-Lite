package com.golemaddons.ui;

import com.golemaddons.config.GolemConfig;
import com.golemaddons.rift.MemeEffects;
import com.golemaddons.rift.RiftDrop;
import com.golemaddons.rift.RiftKill;
import com.golemaddons.rift.RiftMob;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Meme Mode: which Rift kills set it off, sounds and visuals, and a preview of each splash. */
final class MemeModeScreen extends EditorScreen {
	private static final int ROW = 20;
	private int hintY;

	MemeModeScreen(Screen parent) {
		super(Component.translatable("golemaddons.meme.title"), parent);
	}

	@Override
	protected void build() {
		GolemConfig.MemeMode m = working.memeMode;
		int panelW = maxContentWidth(420);
		int inner = panelW - 2 * PANEL_PAD - 2;
		int half = (inner - GAP * 2) / 2;
		int px = (width - panelW) / 2;
		int ix = px + PANEL_PAD + 2;
		int rx = ix + inner - half;
		int mainH = PANEL_LABEL + 2 + 3 * (ROW + 4) + GolemSlider.HEIGHT + 3 + PANEL_PAD;
		int previewH = PANEL_LABEL + 2 + ROW + 4 + ROW + PANEL_PAD;
		int y = centeredTop(mainH + PANEL_GAP + previewH + 24);

		panels.add(new Panel(px, y, panelW, mainH, Component.translatable("golemaddons.meme.panel")));
		int rowY = y + PANEL_LABEL + 2;
		toggle(ix, rowY, inner, "golemaddons.meme.enabled", m.enabled, v -> m.enabled = v);
		rowY += ROW + 4;
		toggle(ix, rowY, half, "golemaddons.meme.zealot", m.zealot, v -> m.zealot = v);
		toggle(rx, rowY, half, "golemaddons.meme.goop", m.goop, v -> m.goop = v);
		rowY += ROW + 4;
		toggle(ix, rowY, half, "golemaddons.meme.visuals", m.visuals, v -> m.visuals = v);
		toggle(rx, rowY, half, "golemaddons.meme.sounds", m.sounds, v -> m.sounds = v);
		rowY += ROW + 4;
		GolemSlider volume = addRenderableWidget(new GolemSlider(ix, rowY, inner, Component.translatable("golemaddons.meme.volume"), 0, 100, 5, 100,
				() -> m.volume, v -> m.volume = (int) v, v -> String.format(Locale.ROOT, "%.0f%%", v), UiText.ACCENT_2));
		volume.setTooltip(Tooltip.create(Component.translatable("golemaddons.meme.volume.tooltip")));
		y += mainH + PANEL_GAP;

		panels.add(new Panel(px, y, panelW, previewH, Component.translatable("golemaddons.meme.panel.preview")));
		rowY = y + PANEL_LABEL + 2;
		preview(ix, rowY, half, "golemaddons.meme.preview.eyes", RiftMob.SPECIAL_ZEALOT, Map.of(RiftDrop.GOLDEN_EYE, 3));
		preview(rx, rowY, half, "golemaddons.meme.preview.divine", RiftMob.SPECIAL_ZEALOT,
				Map.of(RiftDrop.DIVINE_GOLDEN_EYE, 1, RiftDrop.GOLDEN_EYE, 2));
		rowY += ROW + 4;
		preview(ix, rowY, half, "golemaddons.meme.preview.goop", RiftMob.GOOP, Map.of(RiftDrop.GOOP, 2));
		preview(rx, rowY, half, "golemaddons.meme.preview.glob", RiftMob.GOOP, Map.of(RiftDrop.GELATINOUS_GLOB, 1));
		hintY = y + previewH + 5;
		addFooter(saveButton(), cancelButton());
	}

	private void toggle(int x, int y, int w, String key, boolean value, Consumer<Boolean> onChange) {
		addRenderableWidget(GolemCycle.onOffBuilder(value)
				.withTooltip(v -> Tooltip.create(Component.translatable(key + ".tooltip")))
				.create(x, y, w, ROW, Component.translatable(key), (b, v) -> onChange.accept(v)));
	}

	private void preview(int x, int y, int w, String key, RiftMob mob, Map<RiftDrop, Integer> drops) {
		addRenderableWidget(GolemButton.builder(Component.translatable(key), b -> {
			GolemConfig.MemeMode shown = working.memeMode.copy();
			shown.visuals = true;
			MemeEffects.play(new RiftKill(mob, new EnumMap<>(drops), Util.getMillis()), shown);
		}).tooltip(Tooltip.create(Component.translatable("golemaddons.meme.preview.tooltip"))).bounds(x, y, w, ROW).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, Component.translatable("golemaddons.meme.hint"), width / 2, hintY, UiText.DARK_GRAY);
		graphics.centeredText(font, Component.translatable("golemaddons.meme.hint2"), width / 2, hintY + 11, UiText.DARK_GRAY);
	}
}
