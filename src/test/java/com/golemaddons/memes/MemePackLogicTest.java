package com.golemaddons.memes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.golemaddons.config.GolemConfig;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MemePackLogicTest {
	private static final String SHA = "a".repeat(64);

	private static String manifest(String soundFile, String gifFile, long bytes) {
		return """
				{"version":1,"categories":{"terrible":{
				  "sounds":{"say_wallahi":{"file":"%s","sha256":"%s","bytes":%d,"durationMs":2100,"gifs":{"speed_wallahi":5,"aura_peak":1,"missing":3}}},
				  "gifs":{"speed_wallahi":{"file":"%s","sha256":"%s","bytes":100},
				          "aura_peak":{"file":"gifs/terrible/aura_peak.gif","sha256":"%s","bytes":100}}}}}
				""".formatted(soundFile, SHA, bytes, gifFile, SHA, SHA);
	}

	@Test
	void readsAGoodManifest() {
		MemeManifest m = MemeManifest.parse(JsonParser.parseString(manifest("sounds/terrible/say_wallahi.ogg", "gifs/terrible/speed_wallahi.gif", 1000)));
		var c = m.categories().get("terrible");
		assertNotNull(c);
		assertEquals(Map.of("speed_wallahi", 5, "aura_peak", 1), c.sounds().get("say_wallahi").gifs(), "a GIF that isn't there is dropped");
		assertEquals(3, m.assets().size());
	}

	@Test
	void refusesPathsOutsideThePackAndOversizedFiles() {
		MemeManifest escape = MemeManifest.parse(JsonParser.parseString(manifest("../../mods/evil.ogg", "gifs/terrible/speed_wallahi.gif", 1000)));
		assertTrue(escape.categories().isEmpty(), "a sound whose path isn't its own place is dropped, and with it the category");
		MemeManifest gifEscape = MemeManifest.parse(JsonParser.parseString(manifest("sounds/terrible/say_wallahi.ogg", "/etc/passwd", 1000)));
		assertEquals(Map.of("aura_peak", 1), gifEscape.categories().get("terrible").sounds().get("say_wallahi").gifs());
		MemeManifest huge = MemeManifest.parse(JsonParser.parseString(manifest("sounds/terrible/say_wallahi.ogg", "gifs/terrible/speed_wallahi.gif",
				MemeManifest.MAX_SOUND_BYTES + 1)));
		assertTrue(huge.categories().isEmpty());
		assertTrue(MemeManifest.parse(JsonParser.parseString("[]")).categories().isEmpty());
		assertTrue(MemeManifest.parse(JsonParser.parseString("{\"categories\":{\"../x\":{}}}")).categories().isEmpty());
	}

	@Test
	void picksByWeightAndOnlyWhatIsDownloaded() {
		MemeManifest m = MemeManifest.parse(JsonParser.parseString(manifest("sounds/terrible/say_wallahi.ogg", "gifs/terrible/speed_wallahi.gif", 1000)));
		Random r = new Random(1);
		Map<String, Integer> seen = new HashMap<>();
		for (int i = 0; i < 6000; i++) seen.merge(m.pick("terrible", r, a -> true).gif().id(), 1, Integer::sum);
		double ratio = seen.get("speed_wallahi") / (double) seen.get("aura_peak");
		assertTrue(ratio > 4 && ratio < 6, "weights 5:1, got " + seen);
		var noGifs = m.pick("terrible", r, a -> a.file().endsWith(".ogg"));
		assertNotNull(noGifs);
		assertNull(noGifs.gif(), "the sound still plays when none of its GIFs is downloaded");
		assertNull(m.pick("terrible", r, a -> false), "nothing downloaded, nothing to play");
		assertNull(m.pick("great", r, a -> true));
	}

	/**
	 * A hand-made 2x1 GIF: frame 1 is black then red and clears itself when done (restore to background); frame 2 paints
	 * one black pixel at x=1. So frame 2 must be transparent then black, which checks offsets and disposal both.
	 */
	private static final int[] TWO_FRAMES = {
			'G', 'I', 'F', '8', '9', 'a', 2, 0, 1, 0, 0x80, 0, 0, 0, 0, 0, 0xFF, 0, 0,
			0x21, 0xF9, 4, 0x08, 10, 0, 0, 0, 0x2C, 0, 0, 0, 0, 2, 0, 1, 0, 0, 2, 2, 0x44, 0x0A, 0,
			0x21, 0xF9, 4, 0x04, 20, 0, 0, 0, 0x2C, 1, 0, 0, 0, 1, 0, 1, 0, 0, 2, 2, 0x44, 0x01, 0,
			0x3B};

	@Test
	void decodesFramesWithOffsetsAndDisposal() throws Exception {
		byte[] bytes = new byte[TWO_FRAMES.length];
		for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) TWO_FRAMES[i];
		GifFrames f = GifFrames.read(new ByteArrayInputStream(bytes));
		assertEquals(2, f.width());
		assertEquals(1, f.height());
		assertEquals(2, f.frames().size());
		assertEquals(0xFF000000, f.frames().get(0)[0]);
		assertEquals(0xFFFF0000, f.frames().get(0)[1]);
		assertEquals(0, f.frames().get(1)[0] >>> 24, "frame 1 cleared itself");
		assertEquals(0xFF000000, f.frames().get(1)[1], "frame 2 drew at its offset");
		assertEquals(100, f.delaysMs()[0]);
		assertEquals(200, f.delaysMs()[1]);
		assertEquals(1, f.frameAt(150));
	}

	@Test
	void refusesHugeGifs() {
		byte[] bytes = new byte[TWO_FRAMES.length];
		for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) TWO_FRAMES[i];
		bytes[6] = 0x10; // 2064 wide
		bytes[7] = 0x08;
		org.junit.jupiter.api.Assertions.assertThrows(java.io.IOException.class, () -> GifFrames.read(new ByteArrayInputStream(bytes)));
	}

	@Test
	void frameTimingLoops() {
		GifFrames f = new GifFrames(1, 1, List.of(new int[1], new int[1], new int[1]), new int[] {100, 50, 100});
		assertEquals(0, f.frameAt(0));
		assertEquals(1, f.frameAt(120));
		assertEquals(2, f.frameAt(160));
		assertEquals(0, f.frameAt(250));
	}

	@Test
	void outcomesMapToCategoriesMostSpecificFirst() {
		GolemConfig.MemeMode m = new GolemConfig.MemeMode();
		assertEquals("great", m.categoryFor(List.of("drop.golden_eye.3", "drop.golden_eye", "kill.special_zealot")));
		assertEquals("good", m.categoryFor(List.of("drop.rift_pass.1", "drop.rift_pass", "kill.special_zealot")));
		m.tiers.put("drop.rift_pass", "off");
		assertNull(m.categoryFor(List.of("drop.rift_pass.1", "drop.rift_pass", "kill.special_zealot")));
		assertNull(m.categoryFor(List.of("kill.special_zealot")));
	}
}
