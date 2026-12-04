package com.golemaddons.rift;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Groups kills and drops into one event per kill. A kill opens a short window; drops that land in it (announced in
 * chat, or appearing in your inventory) are that kill's. The same drop seen both ways counts once: per item the
 * larger of the two counts wins. A drop with no kill seen (killed with something we couldn't attribute) still makes
 * a kill of the mob whose table it's from. No game types, so it's tested on its own.
 */
public final class RiftKillTracker {
	/** How long after a death its drops can still arrive (chat and the item pickup both land within a second). */
	public static final long WINDOW_MS = 1_200;

	private static final class Pending {
		final RiftMob mob;
		final long at;
		/** A death was seen for it (not only drops). */
		boolean died;
		final Map<RiftDrop, Integer> chat = new EnumMap<>(RiftDrop.class);
		final Map<RiftDrop, Integer> inventory = new EnumMap<>(RiftDrop.class);
		/** From the kill's result line: the same drops the DROP! lines and the pickup report, so never added to them. */
		final Map<RiftDrop, Integer> results = new EnumMap<>(RiftDrop.class);

		Pending(RiftMob mob, long at) {
			this.mob = mob;
			this.at = at;
		}
	}

	private final List<Pending> open = new ArrayList<>();
	private final Consumer<RiftKill> out;

	public RiftKillTracker(Consumer<RiftKill> out) {
		this.out = out;
	}

	/** A mob you hit died. Joins drops already read for the same mob whose death hadn't been seen yet. */
	public void killed(RiftMob mob, long now) {
		flush(now);
		for (Pending p : open) {
			if (p.mob == mob && !p.died) {
				p.died = true;
				return;
			}
		}
		Pending p = new Pending(mob, now);
		p.died = true;
		open.add(p);
	}

	/** A drop announced for a kill whose result line names the mob (never starts a second kill of it). */
	public void result(RiftMob mob, RiftDrop drop, int count, long now) {
		flush(now);
		Pending p = find(mob);
		if (p == null) {
			p = new Pending(mob, now);
			open.add(p);
		}
		p.results.merge(drop, count, Math::max);
	}

	/** A drop line in chat. */
	public void chat(RiftDrop drop, int count, long now) {
		flush(now);
		pendingFor(drop, now).chat.merge(drop, count, Integer::sum);
	}

	/** Items that just appeared in your inventory. */
	public void inventory(RiftDrop drop, int count, long now) {
		flush(now);
		Pending p = find(drop.mob);
		// Pickups with no kill to pin them on are anything (a trade, a stash): only kills count them.
		if (p != null) p.inventory.merge(drop, count, Integer::sum);
	}

	/** Emits every kill whose window has closed. Call each tick. */
	public void flush(long now) {
		for (int i = 0; i < open.size(); ) {
			Pending p = open.get(i);
			if (now - p.at < WINDOW_MS) {
				i++;
				continue;
			}
			open.remove(i);
			Map<RiftDrop, Integer> drops = new EnumMap<>(RiftDrop.class);
			p.chat.forEach((d, n) -> drops.merge(d, n, Math::max));
			p.inventory.forEach((d, n) -> drops.merge(d, n, Math::max));
			p.results.forEach((d, n) -> drops.merge(d, n, Math::max));
			out.accept(new RiftKill(p.mob, drops, p.at));
		}
	}

	/** Forget everything (left the Rift, disconnected). */
	public void clear() {
		open.clear();
	}

	private Pending find(RiftMob mob) {
		for (int i = open.size() - 1; i >= 0; i--) if (open.get(i).mob == mob) return open.get(i);
		return null;
	}

	private Pending pendingFor(RiftDrop drop, long now) {
		Pending p = find(drop.mob);
		if (p == null) {
			p = new Pending(drop.mob, now);
			open.add(p);
		}
		return p;
	}
}
