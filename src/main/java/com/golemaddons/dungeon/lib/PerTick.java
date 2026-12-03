package com.golemaddons.dungeon.lib;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Work done from frame callbacks, made afresh at most once per client tick. */
public final class PerTick<T> {
	private static long tick;
	private static boolean ready;

	private final Map<Object, T> made = new HashMap<>();
	private long madeAt = -1;

	public static void init() {
		if (ready) return;
		ready = true;
		ClientTickEvents.END_CLIENT_TICK.register(mc -> tick++);
	}

	/** The tick it is now, counted from when the mod started. */
	public static long now() {
		return tick;
	}

	public T get(Supplier<T> make) {
		return get("", make);
	}

	public T get(Object key, Supplier<T> make) {
		if (madeAt != tick) {
			made.clear();
			madeAt = tick;
		}
		return made.computeIfAbsent(key, k -> make.get());
	}
}
