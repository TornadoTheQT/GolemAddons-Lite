package com.golemaddons.rift;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a drop out of a server chat line: "EPIC DROP! Golden Eye" (a Golden Eye's line has no Magic Find; each eye
 * may be its own line), "LEGENDARY DROP! Rift Pass", "RARE DROP! 2x Goop (+50% Magic Find)", "PRAY TO RNGESUS DROP!
 * (Divine Golden Eye)", "BONUS! You received 3x Golden Eye!", "Golden Eye x2". Notes in brackets at the end, when a
 * line has them, are ignored. Pure, so it's tested on its own.
 */
public final class DropLine {
	/** One drop read from a line: the item and how many. */
	public record Drop(RiftDrop item, int count) {
	}

	private static final Pattern DROP = Pattern.compile("^[A-Z][A-Z ]*DROP!\\s*(.+)$");
	private static final Pattern BONUS = Pattern.compile("^BONUS! You received (.+?)!?$");
	private static final Pattern TRAILING = Pattern.compile("\\s*\\([^()]*\\)\\s*$");
	private static final Pattern PREFIX_COUNT = Pattern.compile("^([\\d,]+)\\s*[x×]\\s*(.+)$");
	private static final Pattern SUFFIX_COUNT = Pattern.compile("^(.+?)\\s+[x×]\\s*([\\d,]+)$");
	private static final int MAX_COUNT = 64;

	private DropLine() {
	}

	/** The Rift drop a line announces to you, or null when it isn't one (or a player typed it). */
	public static Drop parse(String line) {
		if (line == null) return null;
		String l = line.strip();
		Matcher m;
		if ((m = BONUS.matcher(l)).matches()) return item(m.group(1));
		// Player chat always has a colon before the text; a drop line never does.
		if (l.indexOf(':') >= 0) return null;
		return (m = DROP.matcher(l)).matches() ? item(m.group(1)) : null;
	}

	/** "2x Item", "Item x2", "(Item)", with trailing notes like "(+50% Magic Find)" dropped. */
	static Drop item(String text) {
		String item = text.strip();
		Matcher t;
		while ((t = TRAILING.matcher(item)).find() && !item.substring(0, t.start()).isBlank()) item = item.substring(0, t.start());
		if (item.startsWith("(") && item.endsWith(")") && item.indexOf('(', 1) < 0) item = item.substring(1, item.length() - 1);
		int count = 1;
		Matcher c;
		try {
			if ((c = PREFIX_COUNT.matcher(item)).matches()) {
				count = Integer.parseInt(c.group(1).replace(",", ""));
				item = c.group(2);
			} else if ((c = SUFFIX_COUNT.matcher(item)).matches()) {
				count = Integer.parseInt(c.group(2).replace(",", ""));
				item = c.group(1);
			}
		} catch (NumberFormatException e) {
			return null;
		}
		RiftDrop d = RiftDrop.of(item);
		return d == null || count <= 0 || count > MAX_COUNT ? null : new Drop(d, count);
	}
}
