package com.golemaddons.rift;

import java.util.Locale;

/** What a Special Zealot or a Goop can drop, as the server names it, and how many one kill usually gives. */
public enum RiftDrop {
	GOLDEN_EYE(RiftMob.SPECIAL_ZEALOT, "Golden Eye", 1, 3, 0xFFAA00),
	RIFT_PASS(RiftMob.SPECIAL_ZEALOT, "Rift Pass", 1, 1, 0xFF55FF),
	WARDEN_CATALYST(RiftMob.SPECIAL_ZEALOT, "Warden Catalyst", 1, 1, 0xAA00AA),
	LUSTROUS_ORB(RiftMob.SPECIAL_ZEALOT, "Lustrous Orb", 1, 1, 0x55FFFF),
	DIVINE_GOLDEN_EYE(RiftMob.SPECIAL_ZEALOT, "Divine Golden Eye", 1, 1, 0xFFE066),
	GOOP(RiftMob.GOOP, "Goop", 1, 2, 0x55FF55),
	GELATINOUS_GLOB(RiftMob.GOOP, "Gelatinous Glob", 1, 1, 0x5555FF);

	public final RiftMob mob;
	public final String displayName;
	/** The usual range for one kill; a count outside it is still reported as-is. */
	public final int min;
	public final int max;
	/** RGB for the splash. */
	public final int color;

	RiftDrop(RiftMob mob, String displayName, int min, int max, int color) {
		this.mob = mob;
		this.displayName = displayName;
		this.min = min;
		this.max = max;
		this.color = color;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The drop an item's plain name is, matched exactly (so "Divine Golden Eye" is never a "Golden Eye"), or null. */
	public static RiftDrop of(String plainName) {
		if (plainName == null) return null;
		String n = plainName.trim();
		for (RiftDrop d : values()) if (d.displayName.equalsIgnoreCase(n)) return d;
		return null;
	}
}
