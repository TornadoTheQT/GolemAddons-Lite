package com.golemaddons.util;

import com.golemaddons.GolemAddonsClient;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Logging for code that runs every frame or tick. A failure there would otherwise be logged 60+ times a second
 * (a stack trace each time), which on its own can freeze the game; this logs each problem once with its stack
 * trace and stays quiet after. Also notes, once each, a hook that took long enough to cause a visible stutter.
 */
public final class Diag {
	/** A frame at 60 fps is ~16 ms: one hook taking this long is a stutter by itself. */
	public static final long SLOW_NANOS = 50_000_000L;
	private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

	private Diag() {
	}

	/** Logs {@code what} failing, with its stack trace, the first time only. */
	public static void failed(String what, Throwable t) {
		if (SEEN.add("fail:" + what)) GolemAddonsClient.LOGGER.error("{} failed (further failures are not logged)", what, t);
	}

	/** Call with {@link System#nanoTime()} from before the work: warns once if it took {@link #SLOW_NANOS} or more. */
	public static void timed(String what, long startNanos) {
		long took = System.nanoTime() - startNanos;
		if (took >= SLOW_NANOS && SEEN.add("slow:" + what)) {
			GolemAddonsClient.LOGGER.warn("{} took {} ms in one go (a stutter); later slow runs are not logged", what, took / 1_000_000);
		}
	}
}
