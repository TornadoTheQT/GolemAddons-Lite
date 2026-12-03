package com.golemaddons.theme;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The active theme. One volatile reference read by every draw call: switching swaps it and tells the listeners
 * (the menu's colour fields), so no screen or HUD keeps a stale colour.
 */
public final class Themes {
	private static volatile ModTheme theme = ModTheme.DEFAULT;
	private static volatile Palette current = ModTheme.DEFAULT.palette;
	private static final List<Consumer<Palette>> LISTENERS = new ArrayList<>();

	private Themes() {
	}

	public static Palette current() {
		return current;
	}

	public static ModTheme theme() {
		return theme;
	}

	/** Called on the render thread when the config loads or changes. */
	public static void apply(ModTheme next) {
		if (next == null) next = ModTheme.DEFAULT;
		theme = next;
		current = next.palette;
		for (Consumer<Palette> l : LISTENERS) l.accept(current);
	}

	public static void listen(Consumer<Palette> listener) {
		LISTENERS.add(listener);
		listener.accept(current);
	}
}
