package com.golemaddons.scoreboard;

import com.golemaddons.config.GolemConfig;

/** Background themes. Colours are only the defaults: each theme's colours can be changed. */
public enum ScoreboardTheme {
	SOLID(0xFF0E0C18, 0xFF0E0C18, 0xFF9D7BFF, 0xFFFFFFFF),
	GRADIENT(0xFF2A1450, 0xFF0B3A44, 0xFF9D7BFF, 0xFFFFFFFF),
	/** Night sky with drifting green and violet curtains of light and twinkling stars. */
	AURORA(0xFF070A1C, 0xFF31E8A6, 0xFF9D7BFF, 0xFFE8FFF6),
	/** Black with falling green glyphs. */
	MATRIX(0xFF000502, 0xFF00170A, 0xFF00FF66, 0xFF3BFF7A),
	/** Embers rising over a glowing base. */
	FIRE(0xFF140302, 0xFF5A1003, 0xFFFF7A1A, 0xFFFFC24A),
	/** Sunlit water fading to the deep, with light shafts and bubbles. */
	OCEAN(0xFF0B5C7A, 0xFF03122E, 0xFF7FE8FF, 0xFFCFF6FF);

	private final int primary;
	private final int secondary;
	private final int accent;
	private final int particle;

	ScoreboardTheme(int primary, int secondary, int accent, int particle) {
		this.primary = primary;
		this.secondary = secondary;
		this.accent = accent;
		this.particle = particle;
	}

	public GolemConfig.Scoreboard.ThemeColors defaults() {
		return new GolemConfig.Scoreboard.ThemeColors(primary, secondary, accent, particle);
	}

	public String key() {
		return "golemaddons.scoreboard.theme." + name().toLowerCase(java.util.Locale.ROOT);
	}

	/** The scoreboard background that goes with a mod theme: its namesake, else a gradient in the theme's colours. */
	public static ScoreboardTheme forMod(com.golemaddons.theme.ModTheme t) {
		return switch (t) {
			case AURORA -> AURORA;
			case MATRIX -> MATRIX;
			case FIRE -> FIRE;
			case OCEAN -> OCEAN;
			default -> GRADIENT;
		};
	}

	/** Colours for {@link #forMod}: the namesake's own, or the mod theme's accents on a dark gradient. */
	public static GolemConfig.Scoreboard.ThemeColors colorsForMod(com.golemaddons.theme.ModTheme t) {
		return MOD_COLORS.computeIfAbsent(t, ScoreboardTheme::makeColorsForMod);
	}

	private static final java.util.Map<com.golemaddons.theme.ModTheme, GolemConfig.Scoreboard.ThemeColors> MOD_COLORS =
			new java.util.EnumMap<>(com.golemaddons.theme.ModTheme.class);

	private static GolemConfig.Scoreboard.ThemeColors makeColorsForMod(com.golemaddons.theme.ModTheme t) {
		ScoreboardTheme s = forMod(t);
		if (s != GRADIENT) return s.defaults();
		var p = t.palette;
		return new GolemConfig.Scoreboard.ThemeColors(com.golemaddons.theme.Palette.mix(0xFF0A0A12, p.accent() | 0xFF000000, 0.28f),
				com.golemaddons.theme.Palette.mix(0xFF06060A, p.accent2() | 0xFF000000, 0.22f), p.accent(), p.text());
	}

	public static ScoreboardTheme of(String name) {
		if (name != null) {
			for (ScoreboardTheme t : values()) if (t.name().equalsIgnoreCase(name)) return t;
		}
		return AURORA;
	}
}
