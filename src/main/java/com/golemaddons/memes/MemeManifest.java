package com.golemaddons.memes;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * The meme pack's manifest: categories, each with sounds and GIFs, and which GIFs fit each sound (weighted). Parsed
 * defensively: anything malformed, oversized or pointing outside the pack's own folders is dropped, so a bad manifest
 * can at worst play nothing. No game types, so it's tested on its own.
 */
public record MemeManifest(Map<String, Category> categories) {
	public static final int MAX_ENTRIES = 500;
	public static final long MAX_SOUND_BYTES = 4L << 20;
	public static final long MAX_GIF_BYTES = 6L << 20;
	public static final long MAX_TOTAL_BYTES = 64L << 20;
	private static final Pattern NAME = Pattern.compile("[a-z0-9_]{1,48}");
	private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");

	/** One file of the pack: its path inside the pack, hash and size. */
	public record Asset(String file, String sha256, long bytes) {
	}

	public record Sound(String id, Asset asset, long durationMs, Map<String, Integer> gifs) {
	}

	public record Gif(String id, Asset asset) {
	}

	public record Category(String id, Map<String, Sound> sounds, Map<String, Gif> gifs) {
	}

	/** What to play: a sound, and the GIF to show with it (null when none of its GIFs is available). */
	public record Pick(String category, Sound sound, Gif gif) {
	}

	public static MemeManifest parse(JsonElement json) {
		Map<String, Category> out = new LinkedHashMap<>();
		if (!(json instanceof JsonObject root) || !(root.get("categories") instanceof JsonObject cats)) return new MemeManifest(Map.of());
		int entries = 0;
		long total = 0;
		for (var c : cats.entrySet()) {
			String cat = c.getKey().toLowerCase(Locale.ROOT);
			if (!NAME.matcher(cat).matches() || !(c.getValue() instanceof JsonObject co)) continue;
			Map<String, Gif> gifs = new LinkedHashMap<>();
			if (co.get("gifs") instanceof JsonObject go) {
				for (var g : go.entrySet()) {
					if (++entries > MAX_ENTRIES) break;
					Asset a = asset(g.getValue(), "gifs/" + cat + "/" + g.getKey() + ".gif", MAX_GIF_BYTES);
					if (a == null || !NAME.matcher(g.getKey()).matches() || (total += a.bytes) > MAX_TOTAL_BYTES) continue;
					gifs.put(g.getKey(), new Gif(g.getKey(), a));
				}
			}
			Map<String, Sound> sounds = new LinkedHashMap<>();
			if (co.get("sounds") instanceof JsonObject so) {
				for (var s : so.entrySet()) {
					if (++entries > MAX_ENTRIES) break;
					if (!NAME.matcher(s.getKey()).matches() || !(s.getValue() instanceof JsonObject sv)) continue;
					Asset a = asset(sv, "sounds/" + cat + "/" + s.getKey() + ".ogg", MAX_SOUND_BYTES);
					if (a == null || (total += a.bytes) > MAX_TOTAL_BYTES) continue;
					Map<String, Integer> fits = new LinkedHashMap<>();
					if (sv.get("gifs") instanceof JsonObject fo) {
						for (var f : fo.entrySet()) {
							int w = f.getValue().isJsonPrimitive() ? f.getValue().getAsInt() : 0;
							if (w > 0 && gifs.containsKey(f.getKey())) fits.put(f.getKey(), Math.min(w, 1000));
						}
					}
					long dur = sv.get("durationMs") != null && sv.get("durationMs").isJsonPrimitive() ? sv.get("durationMs").getAsLong() : 0;
					sounds.put(s.getKey(), new Sound(s.getKey(), a, Math.clamp(dur, 0, 120_000), Collections.unmodifiableMap(fits)));
				}
			}
			if (!sounds.isEmpty()) out.put(cat, new Category(cat, Collections.unmodifiableMap(sounds), Collections.unmodifiableMap(gifs)));
		}
		return new MemeManifest(Collections.unmodifiableMap(out));
	}

	/** An entry's file, which must be exactly where its name says it is: no path can point anywhere else. */
	private static Asset asset(JsonElement e, String expected, long max) {
		if (!(e instanceof JsonObject o)) return null;
		String file = o.get("file") != null && o.get("file").isJsonPrimitive() ? o.get("file").getAsString() : "";
		String sha = o.get("sha256") != null && o.get("sha256").isJsonPrimitive() ? o.get("sha256").getAsString().toLowerCase(Locale.ROOT) : "";
		long bytes = o.get("bytes") != null && o.get("bytes").isJsonPrimitive() ? o.get("bytes").getAsLong() : -1;
		if (!file.equals(expected) || !SHA256.matcher(sha).matches() || bytes <= 0 || bytes > max) return null;
		return new Asset(file, sha, bytes);
	}

	/** Every file of the pack. */
	public List<Asset> assets() {
		List<Asset> out = new ArrayList<>();
		for (Category c : categories.values()) {
			c.gifs.values().forEach(g -> out.add(g.asset));
			c.sounds.values().forEach(s -> out.add(s.asset));
		}
		return out;
	}

	/**
	 * A random sound of the category whose file is ready, and one of its GIFs that's ready, likelier the higher its
	 * weight. Null when the category has no ready sound.
	 */
	public Pick pick(String category, Random random, Predicate<Asset> ready) {
		Category c = categories.get(category);
		if (c == null) return null;
		List<Sound> sounds = new ArrayList<>();
		for (Sound s : c.sounds.values()) if (ready.test(s.asset)) sounds.add(s);
		if (sounds.isEmpty()) return null;
		Sound s = sounds.get(random.nextInt(sounds.size()));
		int total = 0;
		for (var f : s.gifs.entrySet()) if (ready.test(c.gifs.get(f.getKey()).asset)) total += f.getValue();
		Gif gif = null;
		if (total > 0) {
			int roll = random.nextInt(total);
			for (var f : s.gifs.entrySet()) {
				Gif g = c.gifs.get(f.getKey());
				if (!ready.test(g.asset)) continue;
				if ((roll -= f.getValue()) < 0) {
					gif = g;
					break;
				}
			}
		}
		return new Pick(category, s, gif);
	}
}
