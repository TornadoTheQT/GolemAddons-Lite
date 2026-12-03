package com.golemaddons.dungeon.lib;

import com.golemaddons.theme.Palette;
import com.golemaddons.theme.Themes;

/** Dungeon HUD and overlay colours, from the mod theme ({@link Themes}): refreshed whenever it changes. */
public final class Theme {
	public static int PANEL;
	public static int PANEL_HI;
	public static int LINE;
	public static int HUD_BG;
	public static int ACCENT;
	public static int ACCENT_2;
	public static int TEXT;
	public static int MUTED;
	public static int FAINT;
	public static int GOOD;
	public static int BAD;
	public static int WARN;
	public static int OFF;
	public static int HIGHLIGHT;
	public static int HIGHLIGHT_2;
	public static int TRAIL;

	static {
		Themes.listen(Theme::use);
	}

	private Theme() {
	}

	private static void use(Palette p) {
		PANEL = p.panelTop() | 0xE0000000;
		PANEL_HI = p.surfaceHover() | 0xF0000000;
		LINE = 0x14FFFFFF;
		HUD_BG = p.hudBg();
		ACCENT = p.accent();
		ACCENT_2 = p.accent2();
		TEXT = p.text();
		MUTED = p.muted();
		FAINT = p.faint();
		GOOD = p.good();
		BAD = p.bad();
		WARN = p.warn();
		OFF = p.track();
		HIGHLIGHT = p.highlight();
		HIGHLIGHT_2 = p.highlight2();
		TRAIL = p.trail();
	}
}
