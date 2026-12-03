package com.golemaddons.rift;

import java.util.Locale;

/** The Rift mobs Meme Mode reacts to, by the name the server shows over them. */
public enum RiftMob {
	SPECIAL_ZEALOT("Special Zealot"),
	GOOP("Goop");

	public final String displayName;

	RiftMob(String displayName) {
		this.displayName = displayName;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/**
	 * The mob a shown name belongs to, or null. A name tag reads like "[Lv12] Special Zealot 1,200/1,200❤"; Goop must
	 * be the whole word, so "Goop Altar" or a player called Goopy doesn't count.
	 */
	public static RiftMob ofName(String plain) {
		if (plain == null || plain.isEmpty()) return null;
		if (plain.contains("Special Zealot")) return SPECIAL_ZEALOT;
		if (plain.matches("(?:.*[^A-Za-z])?Goop(?:[^A-Za-z].*)?") && !plain.contains("Altar")) return GOOP;
		return null;
	}
}
