package com.golemaddons.rift;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SplashLayoutTest {
	@Test
	void titleAndRowsSitInsideTheBandClearOfTheBottomLine() {
		for (int h : new int[] {240, 360, 480, 1080}) {
			for (boolean big : new boolean[] {true, false}) {
				for (int rows = 0; rows <= 5; rows++) {
					MemeEffects.SplashLayout l = MemeEffects.SplashLayout.of(h, big, rows);
					float titleTop = l.titleCenter() - 4.5f * l.titleScale();
					float titleBottom = l.titleCenter() + 4.5f * l.titleScale();
					assertTrue(titleTop >= l.top() + 4, "room above the title");
					assertTrue(l.rowsTop() >= titleBottom + 3, "rows under the title");
					int lastRowBottom = l.rowsTop() + l.rows() * MemeEffects.SplashLayout.ROW;
					assertTrue(lastRowBottom <= l.bottom() - 2, "the last row clears the bottom line, h=" + h + " rows=" + rows);
				}
			}
		}
	}

	@Test
	void neverOverTheServersTitlesOrTheHotbar() {
		for (int h = 240; h <= 1080; h += 10) {
			for (boolean big : new boolean[] {true, false}) {
				for (int rows = 0; rows <= 5; rows++) {
					MemeEffects.SplashLayout l = MemeEffects.SplashLayout.of(h, big, rows);
					// A server title (4x) starts 40 px above the middle; a subtitle (2x) ends 28 px below it.
					assertTrue(l.bottom() <= h / 2 - 40, "splash reaches the title band, h=" + h + " rows=" + rows);
					assertTrue(l.top() >= 0, "splash off the top, h=" + h + " rows=" + rows);
				}
			}
			assertTrue(SafeZones.gifTop(h) >= h / 2 + 28, "GIF over the subtitle, h=" + h);
			assertTrue(SafeZones.gifBottom(h) <= h - 68, "GIF over the action bar, h=" + h);
		}
	}
}
