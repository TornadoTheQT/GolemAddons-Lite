package com.golemaddons.dungeon.lib;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.config.GolemConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A dungeon feature: its own settings and listeners. Listeners are registered once in {@link #init()} and check
 * {@link #enabled()}, so switching a feature off never has to unregister anything.
 */
public abstract class Feature {
	public final String id;
	public final String name;
	public final String description;
	public final Category category;

	private final BoolSetting enabled;
	private final List<Setting<?>> settings = new ArrayList<>();

	protected Feature(String id, String name, String description, Category category, boolean enabledByDefault) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = new BoolSetting("enabled", "Enabled", description, enabledByDefault);
		this.enabled.key = id + ".enabled";
	}

	/** Called once at startup. */
	public abstract void init();

	/** On when its own switch and the Dungeons master switch are both on. */
	public boolean enabled() {
		return GolemAddonsClient.config().get().dungeons.enabled && enabled.get();
	}

	/** A chat line from this feature, behind the GolemAddons tag. */
	protected Message say() {
		return Message.brief();
	}

	protected <S extends Setting<?>> S add(S setting) {
		setting.key = id + "." + setting.id;
		settings.add(setting);
		return setting;
	}

	/** The settings shown on this feature's row, in order (not counting the on/off switch). */
	public List<Setting<?>> settings() {
		return Collections.unmodifiableList(settings);
	}

	public BoolSetting enabledSetting() {
		return enabled;
	}
}
