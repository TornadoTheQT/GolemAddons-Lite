package com.golemaddons.ui;

import com.golemaddons.autosell.RuleValidator;
import com.golemaddons.theme.Palette;
import com.golemaddons.theme.Themes;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Shared colors and user-facing messages. The colors follow the active theme ({@link Themes}): they're refreshed
 * whenever it changes, so every screen reads the current one.
 */
final class UiText {
	static int WHITE;
	static int GRAY;
	static int DARK_GRAY;
	static int GREEN;
	static int RED;
	static int YELLOW;
	/** The theme's main accent and second accent (violet and teal by default). */
	static int ACCENT;
	static int ACCENT_2;
	static int GOLD;
	/** Widget, panel and screen surfaces. */
	static int LABEL;
	static int SURFACE;
	static int SURFACE_HOVER;
	static int PANEL_TOP;
	static int PANEL_BOTTOM;
	static int HEADER;
	static int SIDEBAR;
	static int BACKDROP;
	static int TINT_TOP;
	static int TINT_BOTTOM;
	static int TRACK;
	static int FIELD;
	static int HUD_BG;

	static {
		Themes.listen(UiText::use);
	}

	private UiText() {
	}

	private static void use(Palette p) {
		WHITE = p.text();
		GRAY = p.muted();
		DARK_GRAY = p.faint();
		GREEN = p.good();
		RED = p.bad();
		YELLOW = p.warn();
		ACCENT = p.accent();
		ACCENT_2 = p.accent2();
		GOLD = p.gold();
		LABEL = p.label();
		SURFACE = p.surface();
		SURFACE_HOVER = p.surfaceHover();
		PANEL_TOP = p.panelTop();
		PANEL_BOTTOM = p.panelBottom();
		HEADER = p.header();
		SIDEBAR = p.sidebar();
		BACKDROP = p.backdrop();
		TINT_TOP = p.tintTop();
		TINT_BOTTOM = p.tintBottom();
		TRACK = p.track();
		FIELD = p.field();
		HUD_BG = p.hudBg();
	}

	static Component problem(RuleValidator.Problem problem, String detail) {
		return Component.translatable("golemaddons.problem." + problem.name().toLowerCase(Locale.ROOT), detail);
	}

	static Component problem(RuleValidator.Result result) {
		return problem(result.problem(), result.detail());
	}

	/** Replaces the alpha channel of an ARGB color, alpha in 0..1. */
	static int withAlpha(int argb, float alpha) {
		int a = Math.round(Math.clamp(alpha, 0f, 1f) * ((argb >>> 24) & 0xFF));
		return (a << 24) | (argb & 0x00FFFFFF);
	}

	/** Linear blend of two ARGB colors, t in 0..1. */
	static int lerpColor(int from, int to, float t) {
		t = Math.clamp(t, 0f, 1f);
		int a = Math.round(((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
		int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
		int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
		int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}
}
