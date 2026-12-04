package com.golemaddons.ui;

import com.golemaddons.config.GolemConfig;
import com.golemaddons.memes.MemePack;
import com.golemaddons.memes.MemePlayer;
import java.util.ArrayList;
import java.util.List;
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
	private int statusX;
	private int statusY;
	private long testFailedAt;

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
		int mainH = PANEL_LABEL + 2 + 4 * (ROW + 4) + GolemSlider.HEIGHT + 3 + PANEL_PAD;
		int previewH = PANEL_LABEL + 2 + ROW + 4 + ROW + PANEL_PAD;
		int packH = PANEL_LABEL + 2 + (ROW + 4) + 12 + 2 * (ROW + 4) + PANEL_PAD;
		int tierRows = (OUTCOMES.size() + 1) / 2;
		int tierH = PANEL_LABEL + 2 + tierRows * (ROW + 4) + PANEL_PAD;
		int y = centeredTop(mainH + previewH + packH + tierH + 3 * PANEL_GAP + 24);

		panels.add(new Panel(px, y, panelW, mainH, Component.translatable("golemaddons.meme.panel")));
		int rowY = y + PANEL_LABEL + 2;
		toggle(ix, rowY, half, "golemaddons.meme.enabled", m.enabled, v -> m.enabled = v);
		toggle(rx, rowY, half, "golemaddons.meme.spawns", m.spawns, v -> m.spawns = v);
		rowY += ROW + 4;
		toggle(ix, rowY, half, "golemaddons.meme.zealot", m.zealot, v -> m.zealot = v);
		toggle(rx, rowY, half, "golemaddons.meme.goop", m.goop, v -> m.goop = v);
		rowY += ROW + 4;
		toggle(ix, rowY, half, "golemaddons.meme.splash", m.splash, v -> m.splash = v);
		toggle(rx, rowY, half, "golemaddons.meme.visuals", m.visuals, v -> m.visuals = v);
		rowY += ROW + 4;
		toggle(ix, rowY, inner, "golemaddons.meme.sounds", m.sounds, v -> m.sounds = v);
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
		y += previewH + PANEL_GAP;

		// The meme pack: on/off, download now, what's there, and a test of each category.
		panels.add(new Panel(px, y, panelW, packH, Component.translatable("golemaddons.memes.panel")));
		rowY = y + PANEL_LABEL + 2;
		toggle(ix, rowY, half, "golemaddons.memes.enabled", m.pack, v -> m.pack = v);
		addRenderableWidget(GolemButton.builder(Component.translatable("golemaddons.memes.sync"), b -> MemePack.sync())
				.tooltip(Tooltip.create(Component.translatable("golemaddons.memes.sync.tooltip"))).bounds(rx, rowY, half, ROW).build());
		rowY += ROW + 4;
		statusY = rowY;
		statusX = ix;
		rowY += 12;
		for (int i = 0; i < CATEGORIES.size(); i++) {
			String c = CATEGORIES.get(i);
			addRenderableWidget(GolemButton.builder(Component.translatable("golemaddons.memes.test", category(c)), b -> {
				if (!MemePlayer.play(c, working.memeMode.volume / 100f, true)) testFailedAt = Util.getMillis();
			}).tooltip(Tooltip.create(Component.translatable("golemaddons.memes.test.tooltip"))).bounds(i % 2 == 0 ? ix : rx, rowY, half, ROW).build());
			if (i % 2 == 1) rowY += ROW + 4;
		}
		y += packH + PANEL_GAP;

		// Which category each kill outcome plays.
		panels.add(new Panel(px, y, panelW, tierH, Component.translatable("golemaddons.memes.panel.tiers")));
		rowY = y + PANEL_LABEL + 2;
		List<String> choices = new ArrayList<>();
		choices.add("off");
		choices.addAll(CATEGORIES);
		for (String c : MemePack.manifest().categories().keySet()) if (!choices.contains(c)) choices.add(c);
		for (int i = 0; i < OUTCOMES.size(); i++) {
			String trigger = OUTCOMES.get(i);
			String current = m.tiers.getOrDefault(trigger, "off");
			if (!choices.contains(current)) choices.add(current);
			addRenderableWidget(GolemCycle.builder(MemeModeScreen::category, current).withValues(List.copyOf(choices))
					.withTooltip(v -> Tooltip.create(Component.translatable("golemaddons.memes.tier.tooltip")))
					.create(i % 2 == 0 ? ix : rx, rowY, half, ROW, Component.translatable("golemaddons.memes.outcome." + trigger.replace('.', '_')),
							(b, v) -> m.tiers.put(trigger, v)));
			if (i % 2 == 1) rowY += ROW + 4;
		}
		hintY = y + tierH + 5;
		addFooter(saveButton(), cancelButton());
	}

	/** The pack's usual categories, worst to best. */
	private static final List<String> CATEGORIES = List.of("terrible", "bad", "good", "great");
	/** Every kill outcome a category can be set for, in the order shown. */
	private static final List<String> OUTCOMES = List.of("spawn.special_zealot", "spawn.goop", "kill.special_zealot.empty", "drop.golden_eye.1", "drop.golden_eye.2",
			"drop.golden_eye.3", "drop.rift_pass", "drop.warden_catalyst", "drop.lustrous_orb", "drop.divine_golden_eye",
			"kill.goop.empty", "drop.goop.1", "drop.goop.2", "drop.gelatinous_glob");

	private static Component category(String c) {
		return Component.translatableWithFallback("golemaddons.memes.category." + c, c).withColor(switch (c) {
			case "terrible" -> UiText.RED;
			case "bad" -> UiText.YELLOW;
			case "good" -> UiText.GREEN;
			case "great" -> UiText.GOLD;
			default -> UiText.GRAY;
		} & 0xFFFFFF);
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
			shown.splash = true;
			MemeEffects.play(new RiftKill(mob, new EnumMap<>(drops), Util.getMillis()), shown);
		}).tooltip(Tooltip.create(Component.translatable("golemaddons.meme.preview.tooltip"))).bounds(x, y, w, ROW).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		boolean failed = Util.getMillis() - testFailedAt < 2500;
		graphics.text(font, failed ? Component.translatable("golemaddons.memes.not_ready") : Component.translatable("golemaddons.memes.pack_status", MemePack.status()),
				statusX, statusY, failed ? UiText.YELLOW : UiText.GRAY, false);
		graphics.centeredText(font, Component.translatable("golemaddons.meme.hint"), width / 2, hintY, UiText.DARK_GRAY);
		graphics.centeredText(font, Component.translatable("golemaddons.meme.hint2"), width / 2, hintY + 11, UiText.DARK_GRAY);
	}
}
