package com.golemaddons.rift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RiftSignalsTest {
	@Test
	void spawnTitles() {
		assertEquals(RiftMob.SPECIAL_ZEALOT, RiftSignals.spawnTitle("Special Zealot"));
		assertEquals(RiftMob.SPECIAL_ZEALOT, RiftSignals.spawnTitle("A Special Zealot has spawned nearby!"));
		assertEquals(RiftMob.GOOP, RiftSignals.spawnTitle("A Goop has spawned nearby!"));
		assertNull(RiftSignals.spawnTitle("Someone: Special Zealot"));
		assertNull(RiftSignals.spawnTitle("Special Zealot 0.42% chance"));
		assertNull(RiftSignals.spawnTitle("The Endstone Protector has spawned!"));
	}

	@Test
	void spawnRollsThatHit() {
		assertEquals(RiftMob.SPECIAL_ZEALOT, RiftSignals.spawnRoll("▶ rare roll Special Zealot (1 in 383, 0.26139%) rolled 0.13772 HIT"));
		assertEquals(RiftMob.SPECIAL_ZEALOT, RiftSignals.spawnRoll("[Roll] Special Zealot 0.1 < 0.22093921% (1 in 453) HIT"));
		assertEquals(RiftMob.SPECIAL_ZEALOT, RiftSignals.spawnRoll("[Debug] Zealot · Roll 0.1/100 · MF 408.06802 · PL 66.12 · Special Zealot HIT · Chance 0.23371%"));
		assertEquals(RiftMob.SPECIAL_ZEALOT, RiftSignals.spawnRoll("[Debug] Zealot · Roll 0.15/100 · Special Zealot hit"));
		assertEquals(RiftMob.GOOP, RiftSignals.spawnRoll("rare roll: Goop (1 in 599, 0.16692%) rolled 0.1 HIT"));
		assertEquals(RiftMob.GOOP, RiftSignals.spawnRoll("Result Goop HIT! Roll 0.12, target 0.16692% (1/599)!"));
	}

	@Test
	void missesAndOtherPlayersAreNotSpawns() {
		assertNull(RiftSignals.spawnRoll("rare roll Special Zealot (1 in 383, 0.26139%) rolled 3.13772 MISS"));
		assertNull(RiftSignals.spawnRoll("[Debug] Zealot · Roll 64.78/100 · Special Zealot miss · Chance 0.23371%"));
		assertNull(RiftSignals.spawnRoll("Result Goop miss! Roll 27.86, target 0.16692% (1/599)!"));
		assertNull(RiftSignals.spawnRoll("[MVP] PlayerFive: ▶ rare roll Special Zealot (1 in 383, 0.26139%) rolled 0.13772 HIT"));
		assertNull(RiftSignals.spawnRoll("[MVP+] Someone: [Roll] Special Zealot 0.1 < 0.22% (1 in 453) HIT"));
		assertNull(RiftSignals.spawnRoll("Goopy hit the ground"));
	}

	@Test
	void killResults() {
		RiftSignals.Result r = RiftSignals.result("▍ Special Zealot 90.49 → Golden Eye · ✔ Warden Catalyst · Rift Pass 80.37");
		assertEquals(RiftMob.SPECIAL_ZEALOT, r.mob());
		assertEquals(List.of(new RiftSignals.Drop(RiftDrop.GOLDEN_EYE, 1), new RiftSignals.Drop(RiftDrop.WARDEN_CATALYST, 1)), r.drops());
		RiftSignals.Result two = RiftSignals.result("▍ Special Zealot 1.2 → 2x Golden Eye · ✔ Lustrous Orb");
		assertEquals(List.of(new RiftSignals.Drop(RiftDrop.GOLDEN_EYE, 2), new RiftSignals.Drop(RiftDrop.LUSTROUS_ORB, 1)), two.drops());
		assertEquals(List.of(new RiftSignals.Drop(RiftDrop.GELATINOUS_GLOB, 1)), RiftSignals.result("▍ Goop 3.3 → Gelatinous Glob").drops());
		assertNull(RiftSignals.result("▍ Zealot 0.091 → [Lvl 1] Enderman · Special Zealot 94.32"), "an ordinary zealot");
		assertNull(RiftSignals.result("RARE DROP! Golden Eye"));
	}

	@Test
	void aResultBeforeTheDeathIsOneKill() {
		List<RiftKill> kills = new ArrayList<>();
		RiftKillTracker t = new RiftKillTracker(kills::add);
		t.result(RiftMob.SPECIAL_ZEALOT, RiftDrop.GOLDEN_EYE, 1, 0);
		t.chat(RiftDrop.GOLDEN_EYE, 1, 10); // the DROP! line for the same eye
		t.killed(RiftMob.SPECIAL_ZEALOT, 50);
		t.flush(10_000);
		assertEquals(1, kills.size());
		assertEquals(1, kills.getFirst().count(RiftDrop.GOLDEN_EYE));
	}

	@Test
	void boltsCreditDeathsAlongTheirPath() {
		Strikes s = new Strikes();
		s.bolt(new double[] {0, 64, 0}, new double[] {30, 64, 0}, 1000);
		assertTrue(s.explains(20, 65, 3, 1500), "beside the path");
		assertFalse(s.explains(20, 65, 12, 1500), "too far from the path");
		assertFalse(s.explains(-10, 64, 0, 1500), "behind you");
		assertFalse(s.explains(20, 64, 0, 1000 + Strikes.BOLT_MS + 1), "too late");
		s.refused(1000 + Strikes.REFUSE_MS - 1);
		assertFalse(s.explains(20, 64, 0, 1500), "the server refused that cast");
	}

	@Test
	void swordAndRoses() {
		Strikes s = new Strikes();
		s.sword(new double[] {10, 64, 10}, 0);
		assertTrue(s.explains(18, 64, 10, 2_900), "inside the blast");
		assertFalse(s.explains(22, 64, 10, 100), "outside the blast");
		assertFalse(s.explains(10, 64, 10, Strikes.SWORD_MS + 1), "after the blast");
		Strikes r = new Strikes();
		r.roses(new double[] {0, 64, 0}, new double[] {20, 64, 0}, 0);
		assertTrue(r.explains(10, 64, 3, 2_000));
		assertFalse(r.explains(10, 64, 5, 2_000), "roses fly a narrower path than a bolt");
	}
}
