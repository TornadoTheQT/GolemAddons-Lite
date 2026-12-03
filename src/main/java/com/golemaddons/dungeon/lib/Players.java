package com.golemaddons.dungeon.lib;

import net.minecraft.client.Minecraft;

public final class Players {
	private Players() {
	}

	/** Your own name. */
	public static String me() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null ? mc.player.getName().getString() : mc.getUser().getName();
	}
}
