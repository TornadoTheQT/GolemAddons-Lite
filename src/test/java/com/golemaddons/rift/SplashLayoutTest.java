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
					int lastRowBottom = l.rowsTop() + Math.max(1, rows) * MemeEffects.SplashLayout.ROW;
					assertTrue(lastRowBottom <= l.bottom() - 2, "the last row clears the bottom line, h=" + h + " rows=" + rows);
				}
			}
		}
	}
}
