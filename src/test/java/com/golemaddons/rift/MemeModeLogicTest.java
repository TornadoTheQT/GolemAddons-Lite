package com.golemaddons.rift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MemeModeLogicTest {
	@Test
	void readsEveryDropShape() {
		assertEquals(new DropLine.Drop(RiftDrop.GOLDEN_EYE, 2), DropLine.parse("RARE DROP! 2x Golden Eye (+50% Magic Find)"));
		assertEquals(new DropLine.Drop(RiftDrop.DIVINE_GOLDEN_EYE, 1), DropLine.parse("PRAY TO RNGESUS DROP! (Divine Golden Eye) (✯ 239%)"));
		assertEquals(new DropLine.Drop(RiftDrop.GOLDEN_EYE, 3), DropLine.parse("BONUS! You received 3x Golden Eye!"));
		assertEquals(new DropLine.Drop(RiftDrop.GOOP, 2), DropLine.parse("RARE DROP! Goop x2"));
		assertEquals(new DropLine.Drop(RiftDrop.GELATINOUS_GLOB, 1), DropLine.parse("EPIC DROP! Gelatinous Glob"));
		assertEquals(new DropLine.Drop(RiftDrop.WARDEN_CATALYST, 1), DropLine.parse("LEGENDARY DROP! Warden Catalyst"));
	}

	@Test
	void goldenEyesAsTheServerSendsThem() {
		// A Golden Eye's line carries no Magic Find; each eye can come as its own line.
		assertEquals(new DropLine.Drop(RiftDrop.GOLDEN_EYE, 1), DropLine.parse("EPIC DROP! Golden Eye"));
		assertEquals(new DropLine.Drop(RiftDrop.GOLDEN_EYE, 1), DropLine.parse("§5§lEPIC DROP! §6Golden Eye".replaceAll("§.", "")));
		assertEquals(new DropLine.Drop(RiftDrop.GOLDEN_EYE, 3), DropLine.parse("EPIC DROP! 3x Golden Eye"));
		assertEquals(new DropLine.Drop(RiftDrop.WARDEN_CATALYST, 1), DropLine.parse("EPIC DROP! Warden Catalyst"));
		assertEquals(new DropLine.Drop(RiftDrop.RIFT_PASS, 1), DropLine.parse("LEGENDARY DROP! Rift Pass"));
		List<RiftKill> kills = new ArrayList<>();
		RiftKillTracker t = new RiftKillTracker(kills::add);
		t.killed(RiftMob.SPECIAL_ZEALOT, 0);
		t.chat(RiftDrop.GOLDEN_EYE, 1, 100);
		t.chat(RiftDrop.GOLDEN_EYE, 1, 120);
		t.flush(10_000);
		assertEquals(2, kills.getFirst().count(RiftDrop.GOLDEN_EYE), "two lines, two eyes");
	}

	@Test
	void ignoresChatOtherItemsAndNonsense() {
		assertNull(DropLine.parse("Steve: RARE DROP! 3x Golden Eye"), "a player typed it");
		assertNull(DropLine.parse("RARE DROP! Summoning Eye"), "not a Rift drop");
		assertNull(DropLine.parse("RARE DROP! 0x Golden Eye"));
		assertNull(DropLine.parse("RARE DROP! 99999999999x Golden Eye"));
		assertNull(DropLine.parse(""));
		assertNull(DropLine.parse(null));
	}

	@Test
	void divineGoldenEyeIsNeverAGoldenEye() {
		assertEquals(RiftDrop.DIVINE_GOLDEN_EYE, RiftDrop.of("Divine Golden Eye"));
		assertEquals(RiftDrop.GOLDEN_EYE, RiftDrop.of("Golden Eye"));
	}

	@Test
	void mobNames() {
		assertEquals(RiftMob.SPECIAL_ZEALOT, RiftMob.ofName("[Lv40] Special Zealot 2,000/2,000❤"));
		assertEquals(RiftMob.GOOP, RiftMob.ofName("[Lv5] Goop 120❤"));
		assertEquals(RiftMob.GOOP, RiftMob.ofName("Goop"));
		assertNull(RiftMob.ofName("Goopy"));
		assertNull(RiftMob.ofName("Goop Altar"));
		assertNull(RiftMob.ofName("Zealot"));
	}

	@Test
	void chatAndPickupOfTheSameDropCountOnce() {
		List<RiftKill> kills = new ArrayList<>();
		RiftKillTracker t = new RiftKillTracker(kills::add);
		t.killed(RiftMob.SPECIAL_ZEALOT, 1000);
		t.chat(RiftDrop.GOLDEN_EYE, 2, 1100);
		t.inventory(RiftDrop.GOLDEN_EYE, 2, 1150);
		t.inventory(RiftDrop.RIFT_PASS, 1, 1200);
		t.flush(1000 + RiftKillTracker.WINDOW_MS - 1);
		assertTrue(kills.isEmpty(), "the window is still open");
		t.flush(1000 + RiftKillTracker.WINDOW_MS);
		assertEquals(1, kills.size());
		assertEquals(2, kills.getFirst().count(RiftDrop.GOLDEN_EYE));
		assertEquals(1, kills.getFirst().count(RiftDrop.RIFT_PASS));
	}

	@Test
	void unannouncedGoopFromTheInventory() {
		List<RiftKill> kills = new ArrayList<>();
		RiftKillTracker t = new RiftKillTracker(kills::add);
		t.killed(RiftMob.GOOP, 0);
		t.inventory(RiftDrop.GOOP, 1, 200);
		t.inventory(RiftDrop.GOOP, 1, 300);
		t.flush(5000);
		assertEquals(2, kills.getFirst().count(RiftDrop.GOOP));
	}

	@Test
	void aKillWithNothingAndPickupsWithNoKill() {
		List<RiftKill> kills = new ArrayList<>();
		RiftKillTracker t = new RiftKillTracker(kills::add);
		t.inventory(RiftDrop.GOLDEN_EYE, 3, 0); // a trade or a stash: no kill, so not counted
		t.killed(RiftMob.GOOP, 10);
		t.flush(5000);
		assertEquals(1, kills.size());
		assertTrue(kills.getFirst().drops().isEmpty());
	}

	@Test
	void anAnnouncedDropWithNoKillSeenStillMakesAKill() {
		List<RiftKill> kills = new ArrayList<>();
		RiftKillTracker t = new RiftKillTracker(kills::add);
		t.chat(RiftDrop.LUSTROUS_ORB, 1, 0);
		t.flush(5000);
		assertEquals(RiftMob.SPECIAL_ZEALOT, kills.getFirst().mob());
	}

	@Test
	void twoKillsDropsGoToTheirOwnMob() {
		List<RiftKill> kills = new ArrayList<>();
		RiftKillTracker t = new RiftKillTracker(kills::add);
		t.killed(RiftMob.SPECIAL_ZEALOT, 0);
		t.killed(RiftMob.GOOP, 10);
		t.chat(RiftDrop.GELATINOUS_GLOB, 1, 50);
		t.chat(RiftDrop.GOLDEN_EYE, 1, 60);
		t.flush(5000);
		assertEquals(2, kills.size());
		RiftKill zealot = kills.stream().filter(k -> k.mob() == RiftMob.SPECIAL_ZEALOT).findFirst().orElseThrow();
		RiftKill goop = kills.stream().filter(k -> k.mob() == RiftMob.GOOP).findFirst().orElseThrow();
		assertEquals(1, zealot.count(RiftDrop.GOLDEN_EYE));
		assertEquals(1, goop.count(RiftDrop.GELATINOUS_GLOB));
	}

	@Test
	void triggersMostSpecificAndRarestFirst() {
		RiftKill kill = new RiftKill(RiftMob.SPECIAL_ZEALOT, java.util.Map.of(RiftDrop.GOLDEN_EYE, 3, RiftDrop.DIVINE_GOLDEN_EYE, 1), 0);
		List<String> ids = MemeTrigger.of(kill).stream().map(MemeTrigger::id).toList();
		assertEquals(List.of("drop.divine_golden_eye.1", "drop.divine_golden_eye", "drop.golden_eye.3", "drop.golden_eye", "kill.special_zealot"), ids);
		RiftKill empty = new RiftKill(RiftMob.GOOP, java.util.Map.of(), 0);
		assertEquals(List.of("kill.goop.empty", "kill.goop"), MemeTrigger.of(empty).stream().map(MemeTrigger::id).toList());
		assertEquals("meme.drop.golden_eye.3", new MemeTrigger("drop.golden_eye.3").soundPath());
	}
}
