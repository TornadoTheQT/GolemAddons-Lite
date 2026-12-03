package com.golemaddons.memes;

import com.golemaddons.GolemAddonsClient;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

/**
 * The meme pack on disk: downloaded from the GolemAddons-Assets repository in the background when the game starts,
 * kept in config/golemaddons/memes, and checked file by file against the manifest's SHA-256. Only that repository is
 * ever read, only over HTTPS, and only the files the manifest names, each within its size limit; files that aren't
 * in the manifest any more are deleted. Offline, the last good pack is used.
 */
public final class MemePack {
	/** Fixed at compile time: nothing in the config, chat or a server can point this anywhere else. */
	static final String BASE = "https://raw.githubusercontent.com/TornadoTheQT/GolemAddons-Assets/main/";
	private static final long MAX_MANIFEST_BYTES = 256 * 1024;
	static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve(GolemAddonsClient.MOD_ID).resolve("memes");

	private static volatile MemeManifest manifest = new MemeManifest(java.util.Map.of());
	/** Files on disk that matched their hash. */
	private static volatile Set<String> verified = Set.of();
	private static volatile String status = "Not loaded";
	private static final AtomicBoolean syncing = new AtomicBoolean();
	private static HttpClient http;

	private MemePack() {
	}

	public static MemeManifest manifest() {
		return manifest;
	}

	public static boolean ready(MemeManifest.Asset a) {
		return a != null && verified.contains(a.file());
	}

	/** A one-line summary for the settings page. */
	public static String status() {
		return status;
	}

	/** The file of an asset on disk (its path is checked when the manifest is read). */
	public static Path file(String packPath) {
		Path p = DIR.resolve(packPath).normalize();
		if (!p.startsWith(DIR)) throw new IllegalArgumentException("outside the pack: " + packPath);
		return p;
	}

	/** Loads what's on disk, then fetches the manifest and any new or changed files. In the background; at most one at a time. */
	public static void sync() {
		if (!syncing.compareAndSet(false, true)) return;
		Thread t = new Thread(() -> {
			try {
				loadLocal();
				update();
			} catch (RuntimeException e) {
				GolemAddonsClient.LOGGER.warn("Meme pack sync failed", e);
				status = "Sync failed: " + e.getClass().getSimpleName();
			} finally {
				syncing.set(false);
			}
		}, "GolemAddons meme pack");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		t.start();
	}

	private static void loadLocal() {
		Path m = DIR.resolve("manifest.json");
		if (!Files.isRegularFile(m)) return;
		try {
			MemeManifest local = MemeManifest.parse(JsonParser.parseString(Files.readString(m)));
			Set<String> ok = new HashSet<>();
			for (MemeManifest.Asset a : local.assets()) if (matches(file(a.file()), a)) ok.add(a.file());
			manifest = local;
			verified = Set.copyOf(ok);
			status = summary();
		} catch (IOException | RuntimeException e) {
			GolemAddonsClient.LOGGER.warn("Ignoring a damaged meme pack manifest", e);
		}
	}

	private static void update() {
		byte[] body = get("manifest.json", MAX_MANIFEST_BYTES);
		if (body == null) {
			status = verified.isEmpty() ? "Offline: no pack downloaded yet" : summary() + " (offline)";
			return;
		}
		JsonElement json;
		try {
			json = JsonParser.parseString(new String(body, StandardCharsets.UTF_8));
		} catch (RuntimeException e) {
			status = "The pack's manifest is damaged";
			return;
		}
		MemeManifest remote = MemeManifest.parse(json);
		Set<String> ok = new HashSet<>();
		int fetched = 0;
		for (MemeManifest.Asset a : remote.assets()) {
			Path f = file(a.file());
			if (!matches(f, a)) {
				status = "Downloading " + (fetched + 1) + "…";
				byte[] data = get(a.file(), a.bytes());
				if (data == null || data.length != a.bytes() || !sha256(data).equals(a.sha256())) {
					GolemAddonsClient.LOGGER.warn("Meme pack file {} failed its check; skipped", a.file());
					continue;
				}
				if (!write(f, data)) continue;
				fetched++;
			}
			ok.add(a.file());
		}
		// The manifest is saved only now, so a pack is never described by a manifest whose files aren't there.
		write(DIR.resolve("manifest.json"), body);
		manifest = remote;
		verified = Set.copyOf(ok);
		prune(remote);
		status = summary() + (fetched > 0 ? " (" + fetched + " new)" : "");
		GolemAddonsClient.LOGGER.info("Meme pack: {}", status);
	}

	private static String summary() {
		int sounds = 0, gifs = 0;
		for (var c : manifest.categories().values()) {
			for (var s : c.sounds().values()) if (ready(s.asset())) sounds++;
			for (var g : c.gifs().values()) if (ready(g.asset())) gifs++;
		}
		return sounds + " sounds, " + gifs + " GIFs";
	}

	/** Deletes files the manifest no longer names. */
	private static void prune(MemeManifest m) {
		Set<Path> keep = new HashSet<>();
		keep.add(DIR.resolve("manifest.json"));
		for (MemeManifest.Asset a : m.assets()) keep.add(file(a.file()));
		try (Stream<Path> walk = Files.walk(DIR)) {
			walk.filter(Files::isRegularFile).filter(p -> !keep.contains(p)).forEach(p -> {
				try {
					Files.deleteIfExists(p);
				} catch (IOException ignored) {
					// tried again next start
				}
			});
		} catch (IOException ignored) {
			// nothing to prune
		}
	}

	private static boolean matches(Path f, MemeManifest.Asset a) {
		try {
			return Files.isRegularFile(f) && Files.size(f) == a.bytes() && sha256(Files.readAllBytes(f)).equals(a.sha256());
		} catch (IOException e) {
			return false;
		}
	}

	private static boolean write(Path f, byte[] data) {
		try {
			Files.createDirectories(f.getParent());
			Path tmp = f.resolveSibling(f.getFileName() + ".part");
			Files.write(tmp, data);
			Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			return true;
		} catch (IOException e) {
			GolemAddonsClient.LOGGER.warn("Could not save meme pack file {}", f, e);
			return false;
		}
	}

	/** A file of the pack, at most {@code max} bytes; null on any failure. */
	private static byte[] get(String path, long max) {
		try {
			if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
			HttpRequest req = HttpRequest.newBuilder(URI.create(BASE + path)).timeout(Duration.ofSeconds(60))
					.header("User-Agent", "GolemAddons").GET().build();
			HttpResponse<InputStream> res = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
			try (InputStream in = res.body()) {
				if (res.statusCode() != 200) return null;
				byte[] data = in.readNBytes((int) Math.min(Integer.MAX_VALUE - 1, max + 1));
				return data.length > max ? null : data;
			}
		} catch (IOException | RuntimeException e) {
			GolemAddonsClient.LOGGER.debug("Meme pack {} failed: {}", path, e.toString());
			return null;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return null;
		}
	}

	static String sha256(byte[] data) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
