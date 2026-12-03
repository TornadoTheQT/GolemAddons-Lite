package com.golemaddons.dungeon.lib;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

/** Reading Dragsim item names, lore and the data the server stamps on items. */
public final class Items {
	private static final Pattern RARITY = Pattern.compile("\\b(VERY SPECIAL|SPECIAL|DIVINE|MYTHIC|LEGENDARY|EPIC|RARE|UNCOMMON|COMMON)\\b");

	private Items() {
	}

	public static String name(ItemStack stack) {
		return stack == null || stack.isEmpty() ? "" : Text.plain(stack.getHoverName());
	}

	public static List<String> lore(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return List.of();
		ItemLore lore = stack.get(DataComponents.LORE);
		return lore == null ? List.of() : lore.lines().stream().map(Text::plain).toList();
	}

	/**
	 * The dragsim.co item id: the server's own tag when it carries one ("entry"), else the name in the site's shape
	 * ("Wither Key" -> "wither_key"). Null for an empty stack.
	 */
	public static String id(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return null;
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data != null) {
			CompoundTag tag = data.copyTag();
			for (String key : new String[] {"entry", "id", "item_id"}) {
				String v = tag.getStringOr(key, "").toLowerCase(Locale.ROOT);
				if (!v.isEmpty()) return v;
			}
		}
		return idOf(itemData(stack).getStringOr("item_name", name(stack)));
	}

	/** A name in the site's id shape: "Golden Eye" -> "golden_eye". */
	public static String idOf(String name) {
		String s = Text.plain(name).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
		return s.isEmpty() ? null : s;
	}

	/** The NPC price the server stamped on the item, or -1. */
	public static long npcSell(ItemStack stack) {
		return itemData(stack).getLongOr("npc_sell_price", -1);
	}

	/** The item's rarity ("LEGENDARY"): as stamped, else from the rarity line at the foot of its lore; "" when none. */
	public static String rarity(ItemStack stack) {
		String stamped = itemData(stack).getStringOr("rarity", "");
		if (!stamped.isEmpty()) return stamped.toUpperCase(Locale.ROOT);
		List<String> lore = lore(stack);
		for (int i = lore.size() - 1; i >= 0; i--) {
			String line = lore.get(i).trim();
			if (line.isEmpty() || !line.equals(line.toUpperCase(Locale.ROOT))) continue;
			Matcher m = RARITY.matcher(line);
			if (m.find()) return m.group(1).replace(' ', '_');
		}
		return "";
	}

	/** Everything the server stamped on the item, as JSON; empty when it carries nothing. */
	public static JsonObject data(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return new JsonObject();
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) return new JsonObject();
		JsonElement json = NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, data.copyTag());
		return json instanceof JsonObject o ? o : new JsonObject();
	}

	private static CompoundTag itemData(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return new CompoundTag();
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? new CompoundTag() : data.copyTag().getCompoundOrEmpty("item_data");
	}
}
