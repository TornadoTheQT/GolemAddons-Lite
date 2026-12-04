package com.golemaddons.rift;

import com.golemaddons.GolemAddonsClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The hooks Meme Mode fires, for sounds, visuals or anything else to hang off. Every kill of a Special Zealot or a
 * Goop you made in the Rift fires {@link #onKill} once, after its drops are in; then {@link #onDrop} once per item it
 * dropped, with the count. Listeners run on the client thread.
 *
 * <pre>
 * MemeHooks.onKill(kill -> { if (kill.count(RiftDrop.GOLDEN_EYE) == 3) ... });
 * MemeHooks.onDrop((drop, count) -> { ... });
 * </pre>
 */
public final class MemeHooks {
	private static final List<Consumer<RiftKill>> KILLS = new ArrayList<>();
	private static final List<BiConsumer<RiftDrop, Integer>> DROPS = new ArrayList<>();
	private static final List<Consumer<RiftMob>> SPAWNS = new ArrayList<>();

	private MemeHooks() {
	}

	public static void onKill(Consumer<RiftKill> listener) {
		KILLS.add(listener);
	}

	public static void onDrop(BiConsumer<RiftDrop, Integer> listener) {
		DROPS.add(listener);
	}

	/** Your Special Zealot or Goop spawned (the server's personal title, or your roll that hit). Once per spawn. */
	public static void onSpawn(Consumer<RiftMob> listener) {
		SPAWNS.add(listener);
	}

	static void spawned(RiftMob mob) {
		for (Consumer<RiftMob> l : SPAWNS) {
			try {
				l.accept(mob);
			} catch (RuntimeException e) {
				com.golemaddons.util.Diag.failed("Meme Mode spawn hook", e);
			}
		}
	}

	static void fire(RiftKill kill) {
		for (Consumer<RiftKill> l : KILLS) {
			try {
				l.accept(kill);
			} catch (RuntimeException e) {
				GolemAddonsClient.LOGGER.error("Meme Mode kill hook failed", e);
			}
		}
		for (Map.Entry<RiftDrop, Integer> e : kill.drops().entrySet()) {
			for (BiConsumer<RiftDrop, Integer> l : DROPS) {
				try {
					l.accept(e.getKey(), e.getValue());
				} catch (RuntimeException ex) {
					GolemAddonsClient.LOGGER.error("Meme Mode drop hook failed", ex);
				}
			}
		}
	}
}
