package com.golemaddons.ui;

import com.golemaddons.config.GolemConfig;
import com.golemaddons.dungeon.DungeonFeatures;
import com.golemaddons.dungeon.lib.BoolSetting;
import com.golemaddons.dungeon.lib.ChoiceSetting;
import com.golemaddons.dungeon.lib.ColorSetting;
import com.golemaddons.dungeon.lib.Feature;
import com.golemaddons.dungeon.lib.Hud;
import com.golemaddons.dungeon.lib.HudElement;
import com.golemaddons.dungeon.lib.IntSetting;
import com.golemaddons.dungeon.lib.Setting;
import com.golemaddons.dungeon.lib.TextSetting;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * One page of the Dungeons section: a panel per feature with its switch, its settings (built from the feature's own
 * setting list) and, for a feature with a HUD, a button to move it.
 */
final class DungeonsScreen extends EditorScreen {
	private static final int ROW = 20;
	private final String page;
	/** Feature descriptions and colour swatches, drawn after the widgets. */
	private final List<Line> lines = new ArrayList<>();
	private final List<Swatch> swatches = new ArrayList<>();

	private record Line(int x, int y, Component text) {
	}

	/** A line of grey text cut to fit {@code w}, done once when the page is built. */
	private Line line(int x, int y, int w, Component text) {
		String s = text.getString();
		if (font.width(s) > w) s = font.plainSubstrByWidth(s, w - font.width("…")) + "…";
		return new Line(x, y, Component.literal(s));
	}

	private record Swatch(int x, int y, ColorSetting setting) {
	}

	private DungeonsScreen(Screen parent, String page) {
		super(Component.translatable("golemaddons.dungeons.page." + page), parent);
		this.page = page;
	}

	static DungeonsScreen map(Screen parent) {
		return new DungeonsScreen(parent, "map");
	}

	static DungeonsScreen puzzles(Screen parent) {
		return new DungeonsScreen(parent, "puzzles");
	}

	static DungeonsScreen alerts(Screen parent) {
		return new DungeonsScreen(parent, "alerts");
	}

	static DungeonsScreen chests(Screen parent) {
		return new DungeonsScreen(parent, "chests");
	}

	@Override
	protected void build() {
		lines.clear();
		swatches.clear();
		GolemConfig.Dungeons d = working.dungeons;
		int panelW = maxContentWidth(440);
		int inner = panelW - 2 * PANEL_PAD - 2;
		int half = (inner - GAP * 2) / 2;
		int px = (width - panelW) / 2;
		int ix = px + PANEL_PAD + 2;
		int rx = ix + inner - half;
		int y = HEADER_HEIGHT + 8;

		if (page.equals("map")) {
			int h = PANEL_LABEL + 2 + ROW + 12 + PANEL_PAD;
			panels.add(new Panel(px, y, panelW, h, Component.translatable("golemaddons.dungeons.panel.master")));
			int rowY = y + PANEL_LABEL + 2;
			addRenderableWidget(GolemCycle.onOffBuilder(d.enabled)
					.withTooltip(v -> Tooltip.create(Component.translatable("golemaddons.dungeons.enabled.tooltip")))
					.create(ix, rowY, inner, ROW, Component.translatable("golemaddons.dungeons.enabled"), (b, v) -> d.enabled = v));
			lines.add(line(ix, rowY + ROW + 3, inner, Component.translatable("golemaddons.dungeons.master.hint")));
			y += h + PANEL_GAP;
		}

		for (DungeonFeatures.Page p : DungeonFeatures.pages()) {
			if (!p.key().equals(page)) continue;
			for (Feature f : p.features()) y = feature(f, d, px, panelW, ix, rx, inner, half, y) + PANEL_GAP;
		}
		addFooter(saveButton(), cancelButton());
	}

	/** One feature's panel; returns its bottom. */
	private int feature(Feature f, GolemConfig.Dungeons d, int px, int panelW, int ix, int rx, int inner, int half, int y) {
		List<Setting<?>> settings = f.settings();
		List<Setting<?>> small = new ArrayList<>();
		List<TextSetting> wide = new ArrayList<>();
		for (Setting<?> s : settings) {
			if (s instanceof TextSetting t) wide.add(t);
			else small.add(s);
		}
		HudElement hud = null;
		for (HudElement e : Hud.elements()) if (e.owner == f) hud = e;
		int rows = 1 + (small.size() + 1) / 2 + wide.size();
		int h = PANEL_LABEL + 2 + 11 + rows * (ROW + 4) + PANEL_PAD - 2;
		panels.add(new Panel(px, y, panelW, h, Component.literal(f.name)));
		int rowY = y + PANEL_LABEL + 1;
		lines.add(line(ix, rowY, inner, Component.literal(f.description)));
		rowY += 11;

		BoolSetting on = f.enabledSetting();
		addRenderableWidget(GolemCycle.onOffBuilder(on.read(d))
				.withTooltip(v -> Tooltip.create(Component.literal(f.description)))
				.create(ix, rowY, hud != null ? half : inner, ROW, Component.translatable("golemaddons.dungeons.feature.enabled"),
						(b, v) -> on.write(d, v)));
		if (hud != null) {
			HudElement e = hud;
			addRenderableWidget(GolemButton.builder(Component.translatable("golemaddons.dungeons.move_hud"), b -> moveHud(e))
					.tooltip(Tooltip.create(Component.translatable("golemaddons.dungeons.move_hud.tooltip", e.name))).bounds(rx, rowY, half, ROW).build());
		}
		rowY += ROW + 4;

		for (int i = 0; i < small.size(); i++) {
			int x = i % 2 == 0 ? ix : rx;
			setting(small.get(i), d, x, rowY, half);
			if (i % 2 == 1 || i == small.size() - 1) rowY += ROW + 4;
		}
		for (TextSetting t : wide) {
			GolemEditBox box = addRenderableWidget(new GolemEditBox(font, ix, rowY, inner, ROW, Component.literal(t.name)));
			box.setMaxLength(t.maxLength);
			box.setValue(t.read(d));
			box.setHint(Component.literal(t.name).withColor(UiText.DARK_GRAY & 0xFFFFFF));
			box.setTooltip(Tooltip.create(Component.literal(t.name + ": " + t.description)));
			box.setResponder(v -> t.write(d, v));
			rowY += ROW + 4;
		}
		return y + h;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private void setting(Setting<?> s, GolemConfig.Dungeons d, int x, int y, int w) {
		Tooltip tip = Tooltip.create(Component.literal(s.description));
		switch (s) {
			case BoolSetting b -> addRenderableWidget(GolemCycle.onOffBuilder(b.read(d)).withTooltip(v -> tip)
					.create(x, y, w, ROW, Component.literal(b.name), (c, v) -> b.write(d, v)));
			case IntSetting i -> {
				GolemSlider slider = addRenderableWidget(new GolemSlider(x, y, w, Component.literal(i.name), i.min, i.max, 1, i.fallback(),
						() -> i.read(d), v -> i.write(d, (int) Math.round(v)), v -> String.format(Locale.ROOT, "%.0f%s", v, i.unit), UiText.ACCENT_2));
				slider.setTooltip(tip);
			}
			case ChoiceSetting c -> {
				List<Enum<?>> values = new ArrayList<>(Arrays.asList((Enum<?>[]) c.options()));
				addRenderableWidget(GolemCycle.builder((Enum<?> v) -> Component.literal(ChoiceSetting.display(v)), (Enum<?>) c.read(d))
						.withValues(values).withTooltip(v -> tip)
						.create(x, y, w, ROW, Component.literal(c.name), (b, v) -> c.write(d, (Enum) v)));
			}
			case ColorSetting c -> {
				GolemEditBox hex = addRenderableWidget(new GolemEditBox(font, x + ROW + 2, y, w - ROW - 2, ROW, Component.literal(c.name)));
				hex.setMaxLength(9);
				hex.setValue(TerminalsScreen.hexOf(c.read(d)));
				hex.setTooltip(Tooltip.create(Component.literal(c.name + ": " + c.description + " (#RRGGBB)")));
				hex.setResponder(text -> {
					Integer v = TerminalsScreen.parseHex(text);
					if (v != null) c.write(d, v);
				});
				swatches.add(new Swatch(x, y, c));
			}
			default -> {
			}
		}
	}

	private void moveHud(HudElement e) {
		GolemConfig.HudPosition pos = working.dungeons.huds.computeIfAbsent(e.id, k -> Hud.defaults(e));
		minecraft.setScreen(new HudEditScreen(self(), Component.literal(e.name), pos, Hud.defaults(e), font -> {
			int[] s = e.draw(null, font, true);
			return s == null ? new int[] {40, 12} : s;
		}, (g, x, y, scale) -> {
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().scale(scale, scale);
			e.draw(g, font, true);
			g.pose().popMatrix();
		}));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		for (Line l : lines) graphics.text(font, l.text, l.x, l.y, UiText.GRAY, false);
		for (Swatch s : swatches) {
			int c = s.setting.read(working.dungeons);
			graphics.fill(s.x, s.y, s.x + ROW, s.y + ROW, UiText.SURFACE);
			graphics.fill(s.x + 3, s.y + 3, s.x + ROW - 3, s.y + ROW - 3, c | 0xFF000000);
			graphics.outline(s.x, s.y, ROW, ROW, 0x40FFFFFF);
		}
	}
}
