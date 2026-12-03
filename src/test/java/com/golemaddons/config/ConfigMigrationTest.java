package com.golemaddons.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.golemaddons.animation.HeldItemAnimation;
import com.golemaddons.dragon.DragonCatalog;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class ConfigMigrationTest {
	private static final String V1 = """
			{
			  "configVersion": 1,
			  "autoSell": {
			    "sellScreenTitlePattern": "Sell Items",
			    "clickDelayTicks": 6,
			    "protectHotbar": false,
			    "rules": [ { "enabled": true, "label": "", "namePattern": "Enchanted Obsidian", "itemId": "", "caseInsensitive": false } ]
			  }
			}""";

	@Test
	void v1IsSplitIntoSellingAndMiningWithoutLosingData() {
		JsonObject root = JsonParser.parseString(V1).getAsJsonObject();
		assertEquals(1, ConfigMigration.migrate(root));
		GolemConfig config = new Gson().fromJson(root, GolemConfig.class);
		config.sanitize();

		assertEquals(2, config.configVersion);
		assertEquals("Sell Items", config.selling.sellScreenTitlePattern);
		assertFalse(config.selling.protectHotbar);
		assertEquals(1, config.miningAutoSell.rules.size());
		assertEquals("Enchanted Obsidian", config.miningAutoSell.rules.get(0).namePattern);
		// New section gets its defaults.
		assertTrue(config.dragonSeller.enabled);
		assertTrue(config.dragonSeller.sellsDragon(DragonCatalog.DragonType.YOUNG));
		assertFalse(config.dragonSeller.sellsDragon(DragonCatalog.DragonType.GOLDEN));
	}

	@Test
	void partialDragonMapsKeepMissingKeysAndDropUnknownOnes() {
		String json = """
				{ "configVersion": 2, "dragonSeller": { "enabled": true,
				  "dragons": { "GOLDEN": true, "NOT_A_DRAGON": true } } }""";
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		assertEquals(2, ConfigMigration.migrate(root));
		GolemConfig config = new Gson().fromJson(root, GolemConfig.class);
		config.sanitize();

		assertTrue(config.dragonSeller.sellsDragon(DragonCatalog.DragonType.GOLDEN));
		// Missing from a stored map = keep: an update never starts selling something unasked.
		assertFalse(config.dragonSeller.sellsDragon(DragonCatalog.DragonType.YOUNG));
		assertFalse(config.dragonSeller.sellsDragon(DragonCatalog.DragonType.CHAOTIC));
		assertFalse(config.dragonSeller.dragons.containsKey("NOT_A_DRAGON"));
		assertEquals(DragonCatalog.DragonType.values().length, config.dragonSeller.dragons.size());
		// A section absent from the file gets the defaults.
		assertTrue(config.dragonSeller.sellsPiece(DragonCatalog.Piece.FRAGMENT));
	}

	@Test
	void renderSectionDefaultsOffAndRoundTrips() {
		JsonObject root = JsonParser.parseString(V1).getAsJsonObject();
		ConfigMigration.migrate(root);
		GolemConfig migrated = new Gson().fromJson(root, GolemConfig.class);
		migrated.sanitize();
		assertFalse(migrated.render.dragonHitboxes, "missing render section defaults to off");

		GolemConfig on = GolemConfig.defaults();
		on.render.dragonHitboxes = true;
		GolemConfig back = new Gson().fromJson(new Gson().toJson(on), GolemConfig.class);
		back.sanitize();
		assertTrue(back.render.dragonHitboxes);
		assertTrue(on.copy().render.dragonHitboxes);

		GolemConfig nulled = new Gson().fromJson("{\"configVersion\":2,\"render\":null}", GolemConfig.class);
		nulled.sanitize();
		assertFalse(nulled.render.dragonHitboxes);
	}

	@Test
	void olderConfigsGetTheNewSectionsWithoutChangingTheirLook() {
		// A 0.1.16 config: no theme, dungeons or meme mode, and a scoreboard from before "follow mod theme".
		GolemConfig old = new Gson().fromJson("{\"configVersion\":2,\"scoreboard\":{\"enabled\":true,\"theme\":\"FIRE\"}}", GolemConfig.class);
		old.sanitize();
		assertEquals("DEFAULT", old.theme);
		assertTrue(old.dungeons.enabled);
		assertFalse(old.memeMode.enabled, "Meme Mode is off until turned on");
		assertFalse(old.scoreboard.followModTheme, "an existing scoreboard keeps the theme it chose");
		assertEquals("FIRE", old.scoreboard.theme);
		assertTrue(GolemConfig.defaults().scoreboard.followModTheme, "a new one follows the mod theme");

		GolemConfig bad = new Gson().fromJson("{\"configVersion\":2,\"theme\":\"PLAID\",\"dungeons\":{\"bools\":null,\"ints\":{\"x\":null},"
				+ "\"huds\":{\"map\":{\"x\":9,\"y\":-3,\"scale\":40}}},\"memeMode\":{\"volume\":500}}", GolemConfig.class);
		bad.sanitize();
		assertEquals("DEFAULT", bad.theme);
		assertTrue(bad.dungeons.bools.isEmpty());
		assertTrue(bad.dungeons.ints.isEmpty());
		assertTrue(bad.dungeons.huds.get("map").x <= 1 && bad.dungeons.huds.get("map").y >= 0);
		assertTrue(bad.dungeons.huds.get("map").scale <= GolemConfig.HudPosition.MAX_SCALE);
		assertEquals(100, bad.memeMode.volume);

		GolemConfig d = GolemConfig.defaults();
		d.dungeons.bools.put("quiz.enabled", false);
		d.dungeons.huds.put("dungeonMap", new GolemConfig.HudPosition(0.5f, 0.5f, 2f));
		GolemConfig copy = d.copy();
		d.dungeons.huds.get("dungeonMap").x = 0f;
		assertFalse(copy.dungeons.bools.get("quiz.enabled"));
		assertEquals(0.5f, copy.dungeons.huds.get("dungeonMap").x, "copies are deep");
	}
}
