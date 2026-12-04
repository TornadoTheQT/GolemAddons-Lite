package com.golemaddons.rift;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * What a kill sets off, most specific first: a drop at an exact count ("drop.golden_eye.3"), a drop at any count
 * ("drop.golden_eye"), the mob with nothing dropped ("kill.goop.empty"), then the mob at all ("kill.goop"). Each one
 * names a sound, {@code golemaddons:meme.<trigger>}: add a sound by that name (a resource pack's sounds.json, or
 * this mod's) and it plays; one that isn't defined is skipped without a word in the log.
 */
public record MemeTrigger(String id) {
	/** Rarest first: when one kill drops several things, the rarest one's sound and splash lead. */
	private static final List<RiftDrop> RARITY = List.of(RiftDrop.DIVINE_GOLDEN_EYE, RiftDrop.LUSTROUS_ORB, RiftDrop.WARDEN_CATALYST,
			RiftDrop.RIFT_PASS, RiftDrop.GELATINOUS_GLOB, RiftDrop.GOLDEN_EYE, RiftDrop.GOOP);

	public static MemeTrigger kill(RiftMob mob) {
		return new MemeTrigger("kill." + mob.id());
	}

	/** Your Special Zealot or Goop spawned: "spawn.special_zealot", "spawn.goop". */
	public static MemeTrigger spawn(RiftMob mob) {
		return new MemeTrigger("spawn." + mob.id());
	}

	public static MemeTrigger empty(RiftMob mob) {
		return new MemeTrigger("kill." + mob.id() + ".empty");
	}

	public static MemeTrigger drop(RiftDrop drop) {
		return new MemeTrigger("drop." + drop.id());
	}

	public static MemeTrigger drop(RiftDrop drop, int count) {
		return new MemeTrigger("drop." + drop.id() + "." + count);
	}

	/** The sound's id path: "meme.drop.golden_eye.3". */
	public String soundPath() {
		return "meme." + id.toLowerCase(Locale.ROOT);
	}

	/** The kill's drops, rarest first. */
	public static List<RiftDrop> byRarity(RiftKill kill) {
		List<RiftDrop> out = new ArrayList<>(kill.drops().keySet());
		out.sort(Comparator.comparingInt(RARITY::indexOf));
		return out;
	}

	/** Every trigger a kill sets off, most specific (and rarest) first. */
	public static List<MemeTrigger> of(RiftKill kill) {
		List<MemeTrigger> out = new ArrayList<>();
		for (RiftDrop d : byRarity(kill)) {
			out.add(drop(d, kill.count(d)));
			out.add(drop(d));
		}
		if (!kill.dropped()) out.add(empty(kill.mob()));
		out.add(kill(kill.mob()));
		return out;
	}

	/** Every trigger there is, for documentation and the settings page. */
	public static List<MemeTrigger> all() {
		List<MemeTrigger> out = new ArrayList<>();
		for (RiftMob m : RiftMob.values()) {
			out.add(spawn(m));
			out.add(kill(m));
			out.add(empty(m));
		}
		for (RiftDrop d : RiftDrop.values()) {
			out.add(drop(d));
			for (int n = d.min; n <= d.max; n++) out.add(drop(d, n));
		}
		return out;
	}
}
