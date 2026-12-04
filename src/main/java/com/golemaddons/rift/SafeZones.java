package com.golemaddons.rift;

/**
 * Where Meme Mode may draw without covering what the server shows. Minecraft draws a server title (4x) just above the
 * middle of the screen and its subtitle (2x) just below; the action bar sits above the hotbar. The splash goes above
 * the title band and a meme GIF between the subtitle and the action bar, so a server's "Special Zealot has spawned
 * nearby!" or a drop pop-up is never covered. In GUI pixels; pure, so it's tested on its own.
 */
public final class SafeZones {
	/** A server title's top (the 4x title at -10 from the middle, with a margin) and a subtitle's bottom. */
	private static final int TITLE_ABOVE = 46;
	private static final int SUBTITLE_BELOW = 32;
	/** The action bar's top, measured up from the bottom of the screen, with a margin. */
	private static final int ACTION_BAR = 74;

	private SafeZones() {
	}

	/** The lowest the splash may reach. */
	public static int splashBottom(int screenHeight) {
		return screenHeight / 2 - TITLE_ABOVE;
	}

	/** The highest a GIF may start. */
	public static int gifTop(int screenHeight) {
		return screenHeight / 2 + SUBTITLE_BELOW;
	}

	/** The lowest a GIF may reach. */
	public static int gifBottom(int screenHeight) {
		return Math.max(gifTop(screenHeight), screenHeight - ACTION_BAR);
	}
}
