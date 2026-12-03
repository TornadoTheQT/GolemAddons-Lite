package com.golemaddons.dungeon;

import com.golemaddons.config.ConfigManager;
import com.golemaddons.dungeon.lib.Area;
import com.golemaddons.dungeon.lib.Chat;
import com.golemaddons.dungeon.lib.Feature;
import com.golemaddons.dungeon.lib.Hud;
import com.golemaddons.dungeon.lib.PerTick;
import com.golemaddons.dungeon.lib.World;
import java.util.ArrayList;
import java.util.List;

/** Every dungeon feature, grouped by the page of the Dungeons section it's set up on. */
public final class DungeonFeatures {
	/** A page of the Dungeons section and the features on it, in order. */
	public record Page(String key, List<Feature> features) {
	}

	private static final List<Page> PAGES = new ArrayList<>();
	private static final List<Feature> ALL = new ArrayList<>();

	private DungeonFeatures() {
	}

	public static void register(ConfigManager config) {
		if (!ALL.isEmpty()) return;
		Area.init();
		Chat.init();
		World.init();
		Hud.init();
		PerTick.init();
		page("map", new DungeonMap(), new RoomTracker(), new RoomGlow(), new TeammateOutline(), new DoorHighlight(), new RoomTrails(),
				new BreakerPath());
		page("puzzles", new Quiz(), new ThreeWeirdos(), new TicTacToe(), new HigherOrLower(), new IceFill(), new IcePath(), new Boulder(),
				new CreeperBeams(), new TeleportMaze(), new SimonSays(), new ArrowAlign(), new Lights());
		page("alerts", new KeyAlerts(), new BloodRoom(), new ScoreAlert(), new TerminalHighlight(), new TerminalStatus());
		page("chests", new ChestRoll(), new ChestProfit());
		for (Feature f : ALL) f.init();
	}

	private static void page(String key, Feature... features) {
		PAGES.add(new Page(key, List.of(features)));
		ALL.addAll(List.of(features));
	}

	public static List<Page> pages() {
		return PAGES;
	}

	public static List<Feature> all() {
		return ALL;
	}
}
