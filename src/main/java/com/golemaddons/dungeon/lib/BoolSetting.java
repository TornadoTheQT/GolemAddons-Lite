package com.golemaddons.dungeon.lib;

import com.golemaddons.config.GolemConfig;

public final class BoolSetting extends Setting<Boolean> {
	public BoolSetting(String id, String name, String description, boolean fallback) {
		super(id, name, description, fallback);
	}

	public boolean on() {
		return get();
	}

	@Override
	public Boolean read(GolemConfig.Dungeons d) {
		return d.bools.getOrDefault(key, fallback);
	}

	@Override
	public void write(GolemConfig.Dungeons d, Boolean value) {
		d.bools.put(key, value);
	}
}
