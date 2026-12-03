package com.golemaddons.theme;

/**
 * One theme's colours by role (ARGB). Menus, HUDs and in-world highlights all draw from the active palette
 * ({@link Themes#current()}), so switching the theme recolours the whole mod at once.
 *
 * @param accent      main accent: selected tabs, toggles, focus outlines
 * @param accent2     second accent: values, progress, positive highlights
 * @param gold        third accent: headings and money
 * @param good        success text and "on" states
 * @param bad         errors and "off" states
 * @param warn        warnings
 * @param text        main text
 * @param muted       secondary text
 * @param faint       hints
 * @param label       widget labels
 * @param surface     widget background
 * @param surfaceHover widget background under the mouse
 * @param panelTop    panel gradient, top
 * @param panelBottom panel gradient, bottom
 * @param header      header and footer bars
 * @param sidebar     section sidebar
 * @param backdrop    full-screen dim behind menus
 * @param tintTop     backdrop glow, top half
 * @param tintBottom  backdrop glow, bottom half
 * @param track       an off toggle's track
 * @param field       text field background
 * @param hudBg       HUD panel background
 * @param highlight   in-world primary highlight (boxes, the thing to click)
 * @param highlight2  in-world secondary highlight (the next one, teammates)
 * @param trail       in-world trails and lines
 */
public record Palette(int accent, int accent2, int gold, int good, int bad, int warn, int text, int muted, int faint, int label,
		int surface, int surfaceHover, int panelTop, int panelBottom, int header, int sidebar, int backdrop, int tintTop,
		int tintBottom, int track, int field, int hudBg, int highlight, int highlight2, int trail) {

	/** {@code argb} with its alpha replaced, alpha in 0..1. */
	public static int alpha(int argb, float alpha) {
		return (Math.round(Math.clamp(alpha, 0f, 1f) * 255) << 24) | (argb & 0xFFFFFF);
	}

	/** Linear blend of two ARGB colours, t in 0..1. */
	public static int mix(int from, int to, float t) {
		t = Math.clamp(t, 0f, 1f);
		int a = Math.round(((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
		int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
		int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
		int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}
}
