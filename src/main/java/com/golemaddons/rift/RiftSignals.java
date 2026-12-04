package com.golemaddons.rift;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the server's personal signals about Special Zealots and Goops from plain chat and title text:
 * <ul>
 * <li>a spawn: the title "Special Zealot" / subtitle "A Special Zealot has spawned nearby!", or a roll that hit,
 * "▶ rare roll Special Zealot (1 in 383, 0.26139%) rolled 0.13772 HIT", "[Roll] Goop 0.1 < 0.22% (1 in 453) HIT",
 * "[Debug] Zealot · Roll 0.1/100 · Special Zealot HIT · Chance 0.23%", a custom "Result Goop HIT! Roll …";</li>
 * <li>a kill's result: "▍ Special Zealot 90.49 → Golden Eye · ✔ Warden Catalyst · Rift Pass 80.37" (the drop after
 * the arrow, and every extra marked ✔; one without ✔ was a roll that missed).</li>
 * </ul>
 * Anything a player typed (a name and a colon before it) is never a signal. Pure, so it's tested on its own.
 */
public final class RiftSignals {
	private static final Pattern PLAYER = Pattern.compile("^(?:\\[[^\\]]{1,24}\\]\\s*)*[A-Za-z0-9_]{1,16}\\s*:\\s");
	private static final Pattern TITLE = Pattern.compile("^(?:a\\s+)?(special zealot|goop)(?:\\s+has spawned(?:\\s+nearby)?)?\\s*[!.]?$",
			Pattern.CASE_INSENSITIVE);
	/** A roll line: it names the mob, says it's a roll, and ends in HIT (not miss). */
	private static final Pattern ROLL_WORD = Pattern.compile("(?i)\\b(?:rare roll|roll|rolled|result)\\b|\\[roll\\]");
	private static final Pattern HIT = Pattern.compile("(?i)(?<![A-Za-z])hit(?![A-Za-z])");
	private static final Pattern MISS = Pattern.compile("(?i)(?<![A-Za-z])miss(?![A-Za-z])");
	private static final Pattern RESULT = Pattern.compile("^▍\\s*(Special Zealot|Goop|Zealot|.+?)\\s+[\\d.]+\\s*→\\s*(.+)$");
	private static final Pattern GOOP_WORD = Pattern.compile("(?<![A-Za-z])Goop(?![A-Za-z])");
	private static final Pattern COUNTED = Pattern.compile("^(?:([\\d,]+)\\s*[x×]\\s*)?(.+?)(?:\\s*[x×]\\s*([\\d,]+))?(?:\\s+[\\d.]+)?$");

	/** One drop a result line gives. */
	public record Drop(RiftDrop item, int count) {
	}

	/** A result line: the mob it was and what it gave of the drops Meme Mode knows. */
	public record Result(RiftMob mob, List<Drop> drops) {
	}

	private RiftSignals() {
	}

	/** The mob whose spawn this title or subtitle announces, or null. */
	public static RiftMob spawnTitle(String plain) {
		if (plain == null) return null;
		Matcher m = TITLE.matcher(plain.strip());
		if (!m.matches()) return null;
		return m.group(1).toLowerCase(Locale.ROOT).startsWith("special") ? RiftMob.SPECIAL_ZEALOT : RiftMob.GOOP;
	}

	/** The mob whose spawn roll this chat line says hit, or null (a miss, someone else's line, anything else). */
	public static RiftMob spawnRoll(String plain) {
		if (plain == null) return null;
		String l = plain.strip();
		if (l.isEmpty() || PLAYER.matcher(l).find() || !ROLL_WORD.matcher(l).find()) return null;
		RiftMob mob = l.contains("Special Zealot") ? RiftMob.SPECIAL_ZEALOT : GOOP_WORD.matcher(l).find() ? RiftMob.GOOP : null;
		if (mob == null) return null;
		// In "[Debug] Zealot · Roll 0.1/100 · Special Zealot HIT", look only at the part about the spawn.
		String part = l;
		for (String seg : l.split("·")) if (seg.contains(mob.displayName)) part = seg;
		return HIT.matcher(part).find() && !MISS.matcher(part).find() ? mob : null;
	}

	/** A kill's result line, or null when this isn't one (or names a mob Meme Mode doesn't follow). */
	public static Result result(String plain) {
		if (plain == null) return null;
		Matcher m = RESULT.matcher(plain.strip());
		if (!m.matches()) return null;
		String who = m.group(1).strip();
		RiftMob mob = who.equals("Special Zealot") ? RiftMob.SPECIAL_ZEALOT : who.equals("Goop") ? RiftMob.GOOP : null;
		if (mob == null) return null;
		List<Drop> drops = new ArrayList<>();
		String[] parts = m.group(2).split("·");
		for (int i = 0; i < parts.length; i++) {
			String p = parts[i].strip();
			// The first part is what the kill gave; later ones are extra rolls, and only those marked ✔ hit.
			if (i > 0) {
				if (!p.startsWith("✔")) continue;
				p = p.substring(1).strip();
			}
			Drop d = counted(p);
			if (d != null) drops.add(d);
		}
		return new Result(mob, drops);
	}

	private static Drop counted(String text) {
		Matcher c = COUNTED.matcher(text.replaceFirst("^\\[Lvl \\d+\\]\\s*", ""));
		if (!c.matches()) return null;
		RiftDrop d = RiftDrop.of(c.group(2));
		if (d == null) return null;
		String n = c.group(1) != null ? c.group(1) : c.group(3);
		try {
			int count = n == null ? 1 : Integer.parseInt(n.replace(",", ""));
			return count > 0 && count <= 64 ? new Drop(d, count) : null;
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
