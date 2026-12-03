package com.golemaddons.dungeon.lib;

import com.golemaddons.config.GolemConfig;

public final class IntSetting extends Setting<Integer> {
	public final int min;
	public final int max;
	public final String unit;

	public IntSetting(String id, String name, String description, int fallback, int min, int max, String unit) {
		super(id, name, description, fallback);
		this.min = min;
		this.max = max;
		this.unit = unit == null ? "" : unit;
	}

	@Override
	public Integer read(GolemConfig.Dungeons d) {
		Integer v = d.ints.get(key);
		return v == null ? fallback : Math.clamp(v, min, max);
	}

	@Override
	public void write(GolemConfig.Dungeons d, Integer value) {
		d.ints.put(key, Math.clamp(value, min, max));
	}
}
