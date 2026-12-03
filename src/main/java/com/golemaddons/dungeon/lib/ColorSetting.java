package com.golemaddons.dungeon.lib;

import com.golemaddons.config.GolemConfig;

/** An ARGB colour. Stored only once the player picks one; until then it follows {@link #fallback}. */
public final class ColorSetting extends Setting<Integer> {
	public ColorSetting(String id, String name, String description, int fallback) {
		super(id, name, description, fallback);
	}

	/** The live colour, ARGB. */
	public int argb() {
		return get();
	}

	@Override
	public Integer read(GolemConfig.Dungeons d) {
		Integer v = d.ints.get(key);
		return v == null ? fallback : v | 0xFF000000;
	}

	@Override
	public void write(GolemConfig.Dungeons d, Integer value) {
		d.ints.put(key, value | 0xFF000000);
	}
}
