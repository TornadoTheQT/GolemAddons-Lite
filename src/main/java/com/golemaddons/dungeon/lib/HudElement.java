package com.golemaddons.dungeon.lib;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A movable on-screen readout owned by a dungeon feature. It draws itself from (0, 0); {@link Hud} places and scales it. */
public abstract class HudElement {
	public final String id;
	public final String name;
	public final Feature owner;
	public final float defaultX;
	public final float defaultY;

	protected HudElement(Feature owner, String id, String name, float defaultX, float defaultY) {
		this.owner = owner;
		this.id = id;
		this.name = name;
		this.defaultX = defaultX;
		this.defaultY = defaultY;
	}

	/** Whether there is anything to show right now; the owner being on is checked for you. */
	protected boolean visible() {
		return true;
	}

	/**
	 * Draws the readout. With {@code sample} it draws example content, so it can be placed while standing anywhere.
	 * {@code g} is null when only measuring.
	 *
	 * @return {width, height}, or null to draw nothing
	 */
	public abstract int[] draw(GuiGraphicsExtractor g, Font font, boolean sample);

	boolean shouldDraw() {
		return owner.enabled() && visible();
	}
}
