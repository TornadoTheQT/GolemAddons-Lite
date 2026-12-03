package com.golemaddons.dungeon.lib;

import com.golemaddons.boss.Sidebar;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

/**
 * Where the player is, from the server's sidebar once a second. The sidebar is read through {@link Sidebar}, which
 * still sees it while GolemAddons hides the server's sidebar for the custom scoreboard.
 */
public final class Area {
	public enum Place { END, CRYPTS, VOID_SEPULTURE, DUNGEON, HUB, RIFT, UNKNOWN }

	private static Place place = Place.UNKNOWN;
	private static List<String> sidebar = List.of();
	private static int ticks;
	private static boolean ready;

	private Area() {
	}

	public static void init() {
		if (ready) return;
		ready = true;
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null) {
				place = Place.UNKNOWN;
				sidebar = List.of();
				return;
			}
			if (++ticks % 20 != 0) return;
			refresh(mc);
		});
	}

	private static void refresh(Minecraft mc) {
		try {
			sidebar = List.copyOf(Sidebar.lines(mc));
		} catch (RuntimeException e) {
			return; // the sidebar changing under us: try again next second
		}
		Place found = Place.UNKNOWN;
		for (String line : sidebar) {
			Place p = classify(line);
			if (p != Place.UNKNOWN) {
				found = p;
				break;
			}
		}
		place = found;
	}

	public static Place place() {
		return place;
	}

	public static boolean inDungeon() {
		return place == Place.DUNGEON;
	}

	/** Sidebar lines as plain text, top to bottom (the title first), refreshed every second. Same list until then. */
	public static List<String> sidebar() {
		return sidebar;
	}

	static Place classify(String line) {
		String s = line.replaceAll("^[^\\p{L}]+", "").trim().toLowerCase(Locale.ROOT);
		if (s.startsWith("the catacombs") || s.startsWith("catacombs")) return Place.DUNGEON;
		if (s.equals("crypts") || s.startsWith("crypts ")) return Place.CRYPTS;
		if (s.startsWith("void sepulture")) return Place.VOID_SEPULTURE;
		if (s.equals("dragon's den") || s.equals("dragons den") || s.equals("the end")) return Place.END;
		if (s.equals("rift") || s.startsWith("the rift") || s.startsWith("rift ")) return Place.RIFT;
		if (s.equals("village") || s.equals("hub") || s.equals("spawn")) return Place.HUB;
		return Place.UNKNOWN;
	}
}
