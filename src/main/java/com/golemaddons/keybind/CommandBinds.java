package com.golemaddons.keybind;

import java.util.ArrayList;
import java.util.List;

/** Pure helpers for command keybinds: splitting the command text and matching modifiers. */
public final class CommandBinds {
	/** Most commands one key press sends, so a typo'd bind can't flood the server. */
	public static final int MAX_COMMANDS = 5;

	private CommandBinds() {
	}

	/**
	 * The commands to send for a bind's text: split on ";", trimmed, leading "/" removed, blanks dropped, at most
	 * {@link #MAX_COMMANDS}. "warp hub; /pets" gives ["warp hub", "pets"].
	 */
	public static List<String> commands(String text) {
		List<String> out = new ArrayList<>();
		if (text == null) return out;
		for (String part : text.split(";")) {
			String c = part.strip();
			while (c.startsWith("/")) c = c.substring(1).strip();
			// Control characters would get the player kicked ("illegal characters in chat").
			c = c.replaceAll("[\\p{Cntrl}§]", "");
			if (c.isEmpty()) continue;
			out.add(c);
			if (out.size() == MAX_COMMANDS) break;
		}
		return out;
	}

	/** Exact modifier match, so G and Ctrl+G can run different commands. */
	public static boolean modifiersMatch(boolean wantCtrl, boolean wantShift, boolean wantAlt, boolean ctrl, boolean shift, boolean alt) {
		return wantCtrl == ctrl && wantShift == shift && wantAlt == alt;
	}

	/** "Ctrl + Shift + " style prefix for a bind's label. */
	public static String modifierPrefix(boolean ctrl, boolean shift, boolean alt) {
		StringBuilder sb = new StringBuilder();
		if (ctrl) sb.append("Ctrl + ");
		if (shift) sb.append("Shift + ");
		if (alt) sb.append("Alt + ");
		return sb.toString();
	}
}
