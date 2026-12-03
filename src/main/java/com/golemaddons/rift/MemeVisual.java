package com.golemaddons.rift;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A custom on-screen effect for a trigger (an image, an animation). Register one with
 * {@link MemeEffects#visual(MemeTrigger, MemeVisual)}; a kill shows the visual of its most specific trigger that has
 * one, else the default splash.
 */
@FunctionalInterface
public interface MemeVisual {
	/**
	 * Draws one frame, {@code seconds} after the kill, on a screen {@code width} x {@code height} GUI pixels.
	 *
	 * @return false once it's finished
	 */
	boolean draw(GuiGraphicsExtractor g, RiftKill kill, float seconds, int width, int height);
}
