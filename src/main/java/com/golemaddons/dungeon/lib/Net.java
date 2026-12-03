package com.golemaddons.dungeon.lib;

import net.minecraft.client.Minecraft;

/** Your connection to the server. */
public final class Net {
	private Net() {
	}

	/** Your ping as the tab list shows it, in ms (0 when unknown). */
	public static long ping() {
		Minecraft mc = Minecraft.getInstance();
		var info = mc.getConnection() == null || mc.player == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
		return info == null ? 0 : Math.clamp(info.getLatency(), 0, 1000);
	}
}
