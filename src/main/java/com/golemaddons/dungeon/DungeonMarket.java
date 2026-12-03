package com.golemaddons.dungeon;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.dungeon.lib.Config;
import com.golemaddons.dungeon.lib.Text;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * dragsim.co's public item catalog (names, tiers, NPC prices) and market (bazaar orders, recent auction sales), for
 * valuing dungeon chests. Both are fetched in the background, at most every 30 minutes for prices and once a day for
 * the catalog, and cached in config/golemaddons/cache so they work offline. Only ever reads; nothing is sent.
 */
public final class DungeonMarket {
	private static final String SITE = "https://dragsim.co";
	private static final Path CACHE = Config.dir().resolve("cache");
	private static final long MARKET_MS = 30 * 60_000L, CATALOG_MS = 24 * 60 * 60_000L;
	private static final int MAX_BYTES = 16 * 1024 * 1024;

	/** One catalog item. {@code tier} is "" when the catalog gives none (a plain game item). */
	public record Item(String id, String name, String tier, long npcSell, String material, String color, String skin) {
	}

	private record Snapshot(Map<String, Item> byId, Map<String, String> byName, Map<String, Long> prices) {
	}

	private static volatile Snapshot data = new Snapshot(Map.of(), Map.of(), Map.of());
	private static final AtomicBoolean fetching = new AtomicBoolean();
	private static volatile long marketAt, catalogAt;
	private static HttpClient http;
	private static boolean loaded;

	private DungeonMarket() {
	}

	/** Loads the cache from disk once and refreshes from the site when it's due. Cheap to call often. */
	public static void touch() {
		long now = System.currentTimeMillis();
		if (!loaded) {
			loaded = true;
			Thread t = new Thread(DungeonMarket::loadCache, "GolemAddons market cache");
			t.setDaemon(true);
			t.start();
			return;
		}
		boolean[] due = claimDue(now);
		if (due != null) {
			Thread t = new Thread(() -> refresh(due[0], due[1]), "GolemAddons market");
			t.setDaemon(true);
			t.start();
		}
	}

	/** {catalog, market} when either is due and no fetch is running (and marks them fetched now), else null. */
	private static boolean[] claimDue(long now) {
		boolean catalog = now - catalogAt > CATALOG_MS, market = now - marketAt > MARKET_MS;
		if (!(market || catalog) || !fetching.compareAndSet(false, true)) return null;
		if (market) marketAt = now;
		if (catalog) catalogAt = now;
		return new boolean[] {catalog, market};
	}

	public static Item item(String id) {
		return id == null ? null : data.byId.get(id.toLowerCase(Locale.ROOT));
	}

	/** The catalog id for an item's shown name ("Wither Key" -> "wither_key"), or null when the catalog doesn't know it. */
	public static String id(String name) {
		if (name == null) return null;
		String plain = Text.plain(name).toLowerCase(Locale.ROOT);
		String id = data.byName.get(plain);
		if (id != null) return id;
		String guess = com.golemaddons.dungeon.lib.Items.idOf(plain);
		return guess != null && data.byId.containsKey(guess) ? guess : null;
	}

	/** One of an item: the bazaar's best bid, else the median recent auction sale, else the NPC price; -1 when unknown. */
	public static long value(String id) {
		if (id == null) return -1;
		Long v = data.prices.get(id.toLowerCase(Locale.ROOT));
		if (v != null && v > 0) return v;
		Item i = item(id);
		return i != null && i.npcSell > 0 ? i.npcSell : -1;
	}

	/** One of an item by its shown name; -1 when unknown. */
	public static long worth(String name) {
		return value(id(name));
	}

	/** An item to show for a catalog id: its game item, leather colour or head skin, and its name in its rarity's colour. */
	public static ItemStack stack(String id, String name, String rarity, String material, String colour, String skin) {
		Item def = item(id);
		String mat = material != null && !material.isEmpty() ? material : def != null ? def.material : "";
		ItemStack s = new ItemStack(material(mat));
		String sk = skin != null && !skin.isEmpty() ? skin : def != null ? def.skin : "";
		if (!sk.isEmpty() && s.is(Items.PLAYER_HEAD)) {
			PropertyMap properties = new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", sk)));
			GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(sk.getBytes(StandardCharsets.UTF_8)), "GolemAddons", properties);
			s.set(DataComponents.PROFILE, ResolvableProfile.createResolved(profile));
		}
		int rgb = rgb(colour != null && !colour.isEmpty() ? colour : def != null ? def.color : "");
		if (rgb >= 0) s.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb));
		String shown = name != null && !name.isEmpty() ? name : def != null ? def.name : id;
		s.set(DataComponents.CUSTOM_NAME, Component.literal(shown).withColor(rarityColor(rarity) & 0xFFFFFF).withStyle(st -> st.withItalic(false)));
		return s;
	}

	/** A rarity's colour, as the game draws its names. */
	public static int rarityColor(String rarity) {
		return switch (rarity == null ? "" : rarity.replace('_', ' ').toUpperCase(Locale.ROOT)) {
			case "UNCOMMON" -> 0xFF55FF55;
			case "RARE" -> 0xFF5555FF;
			case "EPIC" -> 0xFFAA00AA;
			case "LEGENDARY" -> 0xFFFFAA00;
			case "MYTHIC" -> 0xFFFF55FF;
			case "DIVINE" -> 0xFF55FFFF;
			case "SPECIAL", "VERY SPECIAL" -> 0xFFFF5555;
			default -> 0xFFFFFFFF;
		};
	}

	private static net.minecraft.world.item.Item material(String material) {
		String m = material.toLowerCase(Locale.ROOT).replace("minecraft:", "").trim();
		if (m.equals("skull_item") || m.equals("skull")) m = "player_head";
		Identifier id = m.isEmpty() ? null : Identifier.tryParse("minecraft:" + m);
		net.minecraft.world.item.Item found = id == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(id);
		return found == Items.AIR ? Items.BARRIER : found;
	}

	private static int rgb(String color) {
		try {
			String c = color.trim();
			if (c.startsWith("#")) return Integer.parseInt(c.substring(1), 16) & 0xFFFFFF;
			String[] bits = c.split(",");
			if (bits.length == 3) return Integer.parseInt(bits[0].trim()) << 16 | Integer.parseInt(bits[1].trim()) << 8 | Integer.parseInt(bits[2].trim());
		} catch (NumberFormatException ignored) {
			// not a colour
		}
		return -1;
	}

	// ---- loading ----

	private static void loadCache() {
		JsonElement catalog = Config.readJson(CACHE.resolve("catalog.json"));
		JsonElement market = Config.readJson(CACHE.resolve("market.json"));
		try {
			Snapshot s = data;
			Map<String, Item> byId = catalog != null ? catalog(catalog) : s.byId;
			Map<String, Long> prices = market != null ? prices(market) : s.prices;
			data = new Snapshot(byId, names(byId), prices);
			if (catalog != null) catalogAt = modified("catalog.json");
			if (market != null) marketAt = modified("market.json");
		} catch (RuntimeException e) {
			GolemAddonsClient.LOGGER.warn("Ignoring a damaged dragsim.co cache", e);
		}
		// Then fetch at once whatever the cache didn't have fresh, rather than waiting for the next chest.
		boolean[] due = claimDue(System.currentTimeMillis());
		if (due != null) refresh(due[0], due[1]);
	}

	private static long modified(String file) {
		try {
			return Files.getLastModifiedTime(CACHE.resolve(file)).toMillis();
		} catch (IOException e) {
			return 0;
		}
	}

	private static void refresh(boolean catalog, boolean market) {
		try {
			Snapshot s = data;
			Map<String, Item> byId = s.byId;
			Map<String, Long> prices = s.prices;
			if (catalog) {
				JsonElement json = get("/data/catalog.json");
				if (json != null) {
					byId = catalog(json);
					Config.writeJson(CACHE.resolve("catalog.json"), json);
				}
			}
			if (market) {
				JsonElement json = get("/api/market");
				if (json != null) {
					prices = prices(json);
					// Only what valuing needs is kept on disk: the per-item prices.
					JsonObject slim = new JsonObject();
					JsonObject p = new JsonObject();
					prices.forEach(p::addProperty);
					slim.add("prices", p);
					Config.writeJson(CACHE.resolve("market.json"), slim);
				}
			}
			data = new Snapshot(byId, byId == s.byId ? s.byName : names(byId), prices);
		} catch (RuntimeException e) {
			GolemAddonsClient.LOGGER.warn("Could not read dragsim.co prices: {}", e.toString());
		} finally {
			fetching.set(false);
		}
	}

	private static JsonElement get(String path) {
		try {
			if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
			HttpRequest req = HttpRequest.newBuilder(URI.create(SITE + path)).timeout(Duration.ofSeconds(30))
					.header("User-Agent", "GolemAddons").header("Accept", "application/json").GET().build();
			HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
			if (res.statusCode() != 200 || res.body().length > MAX_BYTES) return null;
			return JsonParser.parseString(new String(res.body(), StandardCharsets.UTF_8));
		} catch (IOException | RuntimeException e) {
			GolemAddonsClient.LOGGER.debug("dragsim.co {} failed: {}", path, e.toString());
			return null;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return null;
		}
	}

	static Map<String, Item> catalog(JsonElement json) {
		Map<String, Item> out = new HashMap<>();
		if (!(json instanceof JsonObject root) || !(root.get("items") instanceof JsonObject items)) return out;
		for (var e : items.entrySet()) {
			if (!(e.getValue() instanceof JsonObject o)) continue;
			String id = e.getKey().toLowerCase(Locale.ROOT);
			String skin = o.get("skin") instanceof JsonObject sk ? str(sk, "value") : str(o, "skin");
			long npc = o.get("npc_sell_price") != null && o.get("npc_sell_price").isJsonPrimitive() ? o.get("npc_sell_price").getAsLong() : -1;
			out.put(id, new Item(id, Text.plain(str(o, "name").isEmpty() ? id : str(o, "name")), str(o, "tier").toUpperCase(Locale.ROOT), npc,
					str(o, "material"), str(o, "color"), skin));
		}
		return out;
	}

	private static Map<String, String> names(Map<String, Item> byId) {
		Map<String, String> out = new HashMap<>();
		for (Item i : byId.values()) out.putIfAbsent(i.name.toLowerCase(Locale.ROOT), i.id);
		return out;
	}

	/** Per-item prices from the market answer, or from the slim cache ({"prices": {...}}). */
	static Map<String, Long> prices(JsonElement json) {
		Map<String, Long> out = new HashMap<>();
		if (!(json instanceof JsonObject root)) return out;
		if (root.get("prices") instanceof JsonObject cached) {
			for (var e : cached.entrySet()) if (e.getValue().isJsonPrimitive()) out.put(e.getKey(), e.getValue().getAsLong());
			return out;
		}
		// Recent sales, median per item; then the bazaar's best bid wins for bazaar items.
		Map<String, List<Long>> sold = new HashMap<>();
		if (root.get("sales") instanceof JsonArray sales) {
			for (JsonElement s : sales) {
				if (!(s instanceof JsonObject o) || !(o.get("item") instanceof JsonObject item)) continue;
				String id = str(item, "entry").toLowerCase(Locale.ROOT);
				long unit = o.get("unit_price") != null && o.get("unit_price").isJsonPrimitive() ? o.get("unit_price").getAsLong() : -1;
				if (!id.isEmpty() && unit > 0) sold.computeIfAbsent(id, k -> new ArrayList<>()).add(unit);
			}
		}
		sold.forEach((id, list) -> {
			list.sort(null);
			out.put(id, list.get(list.size() / 2));
		});
		if (root.get("products") instanceof JsonArray products) {
			for (JsonElement p : products) {
				if (!(p instanceof JsonObject o)) continue;
				String id = str(o, "id").toLowerCase(Locale.ROOT);
				long bid = o.get("best_bid") != null && o.get("best_bid").isJsonPrimitive() ? o.get("best_bid").getAsLong() : -1;
				if (!id.isEmpty() && bid > 0) out.put(id, bid);
			}
		}
		return out;
	}

	private static String str(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
	}
}
