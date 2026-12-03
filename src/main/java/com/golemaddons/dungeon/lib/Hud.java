package com.golemaddons.dungeon.lib;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.config.GolemConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;

/**
 * Draws the dungeon features' readouts in one HUD layer, each where the player put it (GolemAddons' usual HUD
 * position: a fraction of the free space across and down, and a scale), plus the toast.
 */
public final class Hud {
	private static final List<HudElement> ELEMENTS = new ArrayList<>();
	/** Each element's size as last drawn: it's placed by that, so it's drawn once a frame rather than measured first. */
	private static final java.util.Map<HudElement, int[]> SIZES = new java.util.IdentityHashMap<>();
	private static boolean ready;

	private Hud() {
	}

	public static void init() {
		if (ready) return;
		ready = true;
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(GolemAddonsClient.MOD_ID, "dungeon_huds"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.options.hideGui || mc.player == null) return;
			if (mc.screen == null || mc.screen instanceof ChatScreen) drawAll(g, mc);
			Toast.draw(g);
		});
	}

	public static void register(HudElement element) {
		ELEMENTS.add(element);
	}

	public static List<HudElement> elements() {
		return Collections.unmodifiableList(ELEMENTS);
	}

	/** Where an element sits: the saved position, or its default. */
	public static GolemConfig.HudPosition position(GolemConfig.Dungeons d, HudElement e) {
		GolemConfig.HudPosition p = d.huds.get(e.id);
		return p != null ? p : defaults(e);
	}

	public static GolemConfig.HudPosition defaults(HudElement e) {
		return new GolemConfig.HudPosition(e.defaultX, e.defaultY, 1f);
	}

	private static void drawAll(GuiGraphicsExtractor g, Minecraft mc) {
		GolemConfig.Dungeons d = GolemAddonsClient.config().get().dungeons;
		if (!d.enabled) return;
		Font font = mc.font;
		for (HudElement e : ELEMENTS) {
			try {
				if (!e.shouldDraw()) continue;
				int[] size = SIZES.get(e);
				if (size == null && (size = e.draw(null, font, false)) == null) continue;
				int[] drawn = place(g, e, d, font, size, false, g.guiWidth(), g.guiHeight());
				if (drawn != null) SIZES.put(e, drawn);
			} catch (RuntimeException ex) {
				GolemAddonsClient.LOGGER.error("Dungeon HUD {} failed", e.id, ex);
			}
		}
	}

	/** Draws {@code e} at its place on a screen of the given size; returns the size it drew at. */
	public static int[] place(GuiGraphicsExtractor g, HudElement e, GolemConfig.Dungeons d, Font font, int[] size, boolean sample, int width, int height) {
		GolemConfig.HudPosition p = position(d, e);
		int w = Math.round(size[0] * p.scale);
		int h = Math.round(size[1] * p.scale);
		int x = Math.round(p.x * Math.max(0, width - w));
		int y = Math.round(p.y * Math.max(0, height - h));
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(p.scale, p.scale);
		int[] drawn = e.draw(g, font, sample);
		g.pose().popMatrix();
		return drawn;
	}
}
