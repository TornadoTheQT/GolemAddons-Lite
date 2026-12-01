package com.golemaddons.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class BonemerangHudTest {
	@Test
	void findsBonesLeftToRight() {
		List<String> hotbar = Arrays.asList("Aspect of the End", null, "Bonemerang", "Golden Sword", "Bonemerang",
				"\u2726 Heroic Bonemerang", null, "Bow", "Star");
		assertEquals(List.of(2, 4, 5), BonemerangHud.matchingSlots(hotbar, "bonemerang"));
		assertEquals(List.of(), BonemerangHud.matchingSlots(hotbar, "shortbow"));
	}
}
