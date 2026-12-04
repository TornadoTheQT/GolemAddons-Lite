package com.golemaddons.combat;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BeamLineTest {
	@Test
	void aBoltsParticlesMakeOneLine() {
		List<double[]> pts = new ArrayList<>();
		for (int i = 0; i <= 20; i++) pts.add(new double[] {i, 64 + (i % 2) * 0.2, 0.1 * (i % 3)});
		double[][] ends = BeamLine.ends(pts);
		assertArrayEquals(new double[] {0, 64, 0}, ends[0]);
		assertEquals(20, ends[1][0]);
	}

	@Test
	void scatteredParticlesMakeNothing() {
		List<double[]> pts = new ArrayList<>();
		for (int i = 0; i < 20; i++) pts.add(new double[] {Math.sin(i) * 5, 64 + Math.cos(i * 3) * 5, Math.sin(i * 7) * 5});
		assertNull(BeamLine.ends(pts));
		assertNull(BeamLine.ends(List.of(new double[] {0, 0, 0}, new double[] {5, 0, 0})), "too few");
	}

	@Test
	void ids() {
		assertEquals(Set.of("minecraft:snowflake", "minecraft:item_snowball", "mymod:ice"), BeamLine.ids(" Snowflake, item_snowball,, mymod:ice "));
	}
}
