package com.golemaddons.dungeon.lib;

// Adapted from Lazarus by lauchydev (https://github.com/lauchydev/Lazarus-releases), used with permission.

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Small drawing helpers on top of the vanilla GUI extractor. Everything drawn through
 * here is multiplied by {@link #opacity}, which is how whole screens and readouts fade.
 */
public final class Draw {
	/** Applied to every colour drawn through these helpers; set it, draw, then put it back. */
	public static float opacity = 1f;

	private Draw() {
	}

	/** {@code color} with the current {@link #opacity} applied. */
	public static int fade(int color) {
		if (opacity >= 1f) return color;
		return (Math.round((color >>> 24) * Math.clamp(opacity, 0f, 1f)) << 24) | (color & 0xFFFFFF);
	}

	public static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + h, fade(color));
	}

	/** A rectangle with its corner pixels left out, which reads as softly rounded at GUI scale. */
	public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		if (w < 3 || h < 3) {
			rect(g, x, y, w, h, color);
			return;
		}
		int c = fade(color);
		g.fill(x + 1, y, x + w - 1, y + h, c);
		g.fill(x, y + 1, x + 1, y + h - 1, c);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, c);
	}

	public static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		int c = fade(color);
		g.fill(x + 1, y, x + w - 1, y + 1, c);
		g.fill(x + 1, y + h - 1, x + w - 1, y + h, c);
		g.fill(x, y + 1, x + 1, y + h - 1, c);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, c);
	}

	public static void text(GuiGraphicsExtractor g, Font font, String s, int x, int y, int color) {
		int c = fade(color);
		if ((c >>> 24) > 8) g.text(font, s, x, y, c, true); // nearly clear text would flash fully opaque
	}

	/** Styled text, its own colours kept (a server's gradient, say); {@code color} is for any part without one. */
	public static void text(GuiGraphicsExtractor g, Font font, Component s, int x, int y, int color) {
		int c = fade(color);
		if ((c >>> 24) > 8) g.text(font, s, x, y, c, true);
	}

	/** Styled text already laid out, such as one line split off a longer one. */
	public static void text(GuiGraphicsExtractor g, Font font, FormattedCharSequence s, int x, int y, int color) {
		int c = fade(color);
		if ((c >>> 24) > 8) g.text(font, s, x, y, c, true);
	}

	public static void textRight(GuiGraphicsExtractor g, Font font, String s, int right, int y, int color) {
		text(g, font, s, right - font.width(s), y, color);
	}

	public static void textCentered(GuiGraphicsExtractor g, Font font, String s, int cx, int y, int color) {
		text(g, font, s, cx - font.width(s) / 2, y, color);
	}

	/**
	 * A HUD panel of text lines (colour codes allowed) on a soft translucent backdrop.
	 * @return {width, height}
	 */
	public static int[] panel(GuiGraphicsExtractor g, Font font, List<String> lines) {
		int w = 0;
		for (String l : lines) {
			int tab = l.indexOf('\t');
			// A tab splits a row: the part after it sits against the right edge, a gap clear of the left part.
			w = Math.max(w, tab < 0 ? font.width(l) : font.width(l.substring(0, tab)) + TAB_GAP + font.width(l.substring(tab + 1)));
		}
		int h = lines.size() * (font.lineHeight + 1) + 7;
		w += 10;
		if (g != null) {
			round(g, 0, 0, w, h, Theme.HUD_BG);
			int y = 4;
			for (String l : lines) {
				int tab = l.indexOf('\t');
				if (tab < 0) text(g, font, l, 5, y, Theme.TEXT);
				else {
					text(g, font, l.substring(0, tab), 5, y, Theme.TEXT);
					String right = l.substring(tab + 1);
					text(g, font, right, w - 5 - font.width(right), y, Theme.TEXT);
				}
				y += font.lineHeight + 1;
			}
		}
		return new int[]{w, h};
	}

	/** The least room between a row's left part and its right-aligned part, in pixels. */
	private static final int TAB_GAP = 12;

	public static int alpha(int color, float a) {
		return ((int) (Math.clamp(a, 0f, 1f) * 255) << 24) | (color & 0xFFFFFF);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
