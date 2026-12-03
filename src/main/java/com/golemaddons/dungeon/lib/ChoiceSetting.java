package com.golemaddons.dungeon.lib;

import com.golemaddons.config.GolemConfig;
import java.util.Locale;

/** One of an enum's values, stored by name. */
public final class ChoiceSetting<E extends Enum<E>> extends Setting<E> {
	private final E[] options;

	public ChoiceSetting(String id, String name, String description, E fallback) {
		super(id, name, description, fallback);
		this.options = fallback.getDeclaringClass().getEnumConstants();
	}

	public E[] options() {
		return options;
	}

	@Override
	public E read(GolemConfig.Dungeons d) {
		String v = d.texts.get(key);
		if (v != null) for (E e : options) if (e.name().equals(v)) return e;
		return fallback;
	}

	@Override
	public void write(GolemConfig.Dungeons d, E value) {
		d.texts.put(key, value.name());
	}

	public static String display(Enum<?> value) {
		String n = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
		return Character.toUpperCase(n.charAt(0)) + n.substring(1);
	}
}
