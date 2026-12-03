package com.golemaddons.dungeon.lib;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.config.GolemConfig;

/**
 * One setting of a dungeon feature, stored in {@link GolemConfig.Dungeons} under "feature.key". Reads go to the
 * live config each time (a map lookup), so a saved change applies at once with nothing to reload.
 */
public abstract class Setting<T> {
	public final String id;
	public final String name;
	public final String description;
	protected final T fallback;
	String key;
	/** The config this value was last read from, and the value: settings are read every frame, the config changes on a save. */
	private GolemConfig.Dungeons readFrom;
	private T cached;

	protected Setting(String id, String name, String description, T fallback) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.fallback = fallback;
	}

	/** "feature.setting": set when the feature adds it. */
	public String key() {
		return key;
	}

	public T fallback() {
		return fallback;
	}

	/** This setting's value in the given (possibly working-copy) config. */
	public abstract T read(GolemConfig.Dungeons d);

	public abstract void write(GolemConfig.Dungeons d, T value);

	/** The live value, read again only when the config has been saved since. */
	public T get() {
		GolemConfig.Dungeons d = live();
		if (d != readFrom) {
			cached = read(d);
			readFrom = d;
		}
		return cached;
	}

	/** Changes and saves the live value. */
	public void set(T value) {
		GolemConfig next = GolemAddonsClient.config().get().copy();
		write(next.dungeons, value);
		GolemAddonsClient.config().save(next);
	}

	static GolemConfig.Dungeons live() {
		return GolemAddonsClient.config().get().dungeons;
	}
}
