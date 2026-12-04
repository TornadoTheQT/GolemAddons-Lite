package com.golemaddons.rift;

import java.util.ArrayList;
import java.util.List;

/**
 * Your attacks that could have killed something the server didn't tell us you hit: a zone in the world for a short
 * while. A scythe bolt is the capsule from your eyes to where your aim lands (it flies that way and pierces); a swing
 * is a ball around its target. A death inside a live zone is yours. A cast the server refused ("This ability is on
 * cooldown") is withdrawn. No game types, so it's tested on its own.
 */
public final class Strikes {
	/** How wide a bolt's zone is, and how long after the cast its kills arrive. */
	public static final double BOLT_RADIUS = 6.0;
	public static final long BOLT_MS = 1_500;
	/** A refusal lands this soon after the click it refuses. */
	public static final long REFUSE_MS = 400;

	private record Strike(long at, double[] from, double[] to, double radius, long window) {
		double distanceTo(double x, double y, double z) {
			double dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
			double len2 = dx * dx + dy * dy + dz * dz;
			double t = len2 < 1e-9 ? 0 : Math.clamp(((x - from[0]) * dx + (y - from[1]) * dy + (z - from[2]) * dz) / len2, 0, 1);
			double cx = from[0] + dx * t - x, cy = from[1] + dy * t - y, cz = from[2] + dz * t - z;
			return Math.sqrt(cx * cx + cy * cy + cz * cz);
		}
	}

	private final List<Strike> live = new ArrayList<>();

	/** A Giant's Sword lands where your aim was: a blast this wide around the spot, for this long. */
	public static final double SWORD_RADIUS = 10.0;
	public static final long SWORD_MS = 3_000;
	/** Homing roses (Flower of Truth, Bouquet of Lies): a narrower path, for longer, as they curve onto their target. */
	public static final double ROSE_RADIUS = 4.0;
	public static final long ROSE_MS = 2_400;

	/** A bolt cast now from {@code from} towards {@code to}. */
	public void bolt(double[] from, double[] to, long now) {
		live.add(new Strike(now, from.clone(), to.clone(), BOLT_RADIUS, BOLT_MS));
	}

	/** Roses thrown now from {@code from} towards {@code to}. */
	public void roses(double[] from, double[] to, long now) {
		live.add(new Strike(now, from.clone(), to.clone(), ROSE_RADIUS, ROSE_MS));
	}

	/** A Giant's Sword landing at {@code at}. */
	public void sword(double[] at, long now) {
		live.add(new Strike(now, at.clone(), at.clone(), SWORD_RADIUS, SWORD_MS));
	}

	/** The server said the last cast didn't fire: take back what was cast just before. */
	public void refused(long now) {
		live.removeIf(s -> now - s.at <= REFUSE_MS);
	}

	/** Whether a death at this spot, now, is explained by one of your live strikes. */
	public boolean explains(double x, double y, double z, long now) {
		for (Strike s : live) {
			if (now - s.at <= s.window && s.distanceTo(x, y, z) <= s.radius) return true;
		}
		return false;
	}

	/** Whether any strike is still live (so the world is only scanned for deaths while one is). */
	public boolean any(long now) {
		for (Strike s : live) if (now - s.at <= s.window) return true;
		return false;
	}

	/** Drops strikes past their window. Call each tick. */
	public void expire(long now) {
		live.removeIf(s -> now - s.at > s.window);
	}

	public void clear() {
		live.clear();
	}
}
