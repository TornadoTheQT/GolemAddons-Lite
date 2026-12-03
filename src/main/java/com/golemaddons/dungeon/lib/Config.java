package com.golemaddons.dungeon.lib;

import com.golemaddons.GolemAddonsClient;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;

/** Small data files dungeon features learn into (quiz answers, blood room timings), in config/golemaddons/. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve(GolemAddonsClient.MOD_ID);

	private Config() {
	}

	public static Path dir() {
		return DIR;
	}

	/** Written to a temporary file and moved into place, so a crash never leaves half a file. */
	public static void writeJson(Path file, JsonElement json) {
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(json));
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			GolemAddonsClient.LOGGER.warn("Could not write {}", file, e);
		}
	}

	public static JsonElement readJson(Path file) {
		try {
			return Files.exists(file) ? JsonParser.parseString(Files.readString(file)) : null;
		} catch (IOException | RuntimeException e) {
			GolemAddonsClient.LOGGER.warn("Could not read {}", file, e);
			return null;
		}
	}
}
