package com.golemaddons.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThemeTest {
	/** WCAG relative luminance of an opaque colour. */
	private static double luminance(int rgb) {
		double[] c = new double[3];
		for (int i = 0; i < 3; i++) {
			double v = ((rgb >> (16 - 8 * i)) & 0xFF) / 255.0;
			c[i] = v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
		}
		return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
	}

	/** A translucent colour drawn over a dark scene (the worst case for light text is a bright one; menus dim it first). */
	private static int over(int argb, int below) {
		return Palette.mix(below | 0xFF000000, argb | 0xFF000000, ((argb >>> 24) & 0xFF) / 255f) & 0xFFFFFF;
	}

	private static double contrast(int a, int b) {
		double la = luminance(a), lb = luminance(b);
		return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
	}

	@Test
	void everyThemesTextIsReadable() {
		for (ModTheme t : ModTheme.values()) {
			Palette p = t.palette;
			// Menus sit on the backdrop's dim over the world; take a mid-grey world.
			int behind = over(p.backdrop(), 0x808080);
			int surface = over(p.surface(), behind);
			int panel = over(p.panelTop(), behind);
			assertTrue(contrast(p.label() & 0xFFFFFF, surface) >= 4.5, t + " label on widgets");
			assertTrue(contrast(p.text() & 0xFFFFFF, panel) >= 4.5, t + " text on panels");
			assertTrue(contrast(p.muted() & 0xFFFFFF, panel) >= 3.0, t + " muted text on panels");
		}
	}

	@Test
	void unknownNamesFallBackToDefault() {
		assertEquals(ModTheme.DEFAULT, ModTheme.of(null));
		assertEquals(ModTheme.DEFAULT, ModTheme.of("nope"));
		assertEquals(ModTheme.OCEAN, ModTheme.of(" ocean "));
	}

	@Test
	void defaultIsTheOriginalLook() {
		Palette p = ModTheme.DEFAULT.palette;
		assertEquals(0xFF9D7BFF, p.accent());
		assertEquals(0xFF5CE1C6, p.accent2());
		assertEquals(0xFFE0B04A, p.gold());
		assertEquals(0xD0141220, p.surface());
	}
}
