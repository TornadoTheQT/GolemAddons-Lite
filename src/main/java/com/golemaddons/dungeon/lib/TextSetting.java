package com.golemaddons.dungeon.lib;

import com.golemaddons.config.GolemConfig;

public final class TextSetting extends Setting<String> {
	public final int maxLength;

	public TextSetting(String id, String name, String description, String fallback, int maxLength) {
		super(id, name, description, fallback);
		this.maxLength = Math.min(maxLength, GolemConfig.Dungeons.MAX_TEXT);
	}

	@Override
	public String read(GolemConfig.Dungeons d) {
		String v = d.texts.get(key);
		if (v == null) return fallback;
		return v.length() > maxLength ? v.substring(0, maxLength) : v;
	}

	@Override
	public void write(GolemConfig.Dungeons d, String value) {
		String v = value == null ? "" : value;
		d.texts.put(key, v.length() > maxLength ? v.substring(0, maxLength) : v);
	}
}
