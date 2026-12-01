package com.golemaddons.combat;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.config.ConfigManager;
import com.golemaddons.config.GolemConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Bonemerang HUD: how many Bonemerangs are in your hotbar and how many are ready (not on cooldown).
 */
public final class BonemerangHud {
	private static final int PAD = 3;
	private static volatile GolemConfig.BoneSwap settings = new GolemConfig.BoneSwap();

	private BonemerangHud() {
	}

	public static void register(ConfigManager config) {
		config.addListener(c -> settings = c.boneSwap.copy());
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(GolemAddonsClient.MOD_ID, "bonemerang_hud"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			GolemConfig.BoneSwap s = settings;
			if (!s.enabled || mc.player == null || mc.options.hideGui || mc.screen != null) return;
			int[] counts = counts(mc, s.itemName);
			if (counts[0] == 0 && !s.showWhenNone) return;
			Component text = text(counts[1], counts[0]);
			int[] size = size(mc.font, text);
			int sw = mc.getWindow().getGuiScaledWidth();
			int sh = mc.getWindow().getGuiScaledHeight();
			int x = Math.round(s.hud.x * Math.max(0, sw - size[0] * s.hud.scale));
			int y = Math.round(s.hud.y * Math.max(0, sh - size[1] * s.hud.scale));
			draw(g, mc.font, x, y, s.hud.scale, text, counts[1] == counts[0] && counts[0] > 0);
		});
	}

	/** {total, ready} for the hotbar items whose name contains {@code fragment}. */
	private static int[] counts(Minecraft mc, String fragment) {
		var inventory = mc.player.getInventory();
		List<String> names = new ArrayList<>();
		for (int i = 0; i < 9; i++) {
			ItemStack stack = inventory.getItem(i);
			names.add(stack.isEmpty() ? null : stack.getHoverName().getString());
		}
		List<Integer> slots = matchingSlots(names, fragment);
		int ready = 0;
		for (int slot : slots) {
			if (!mc.player.getCooldowns().isOnCooldown(inventory.getItem(slot))) ready++;
		}
		return new int[] {slots.size(), ready};
	}

	/** The hotbar slots (0-8) holding an item whose name contains {@code fragment}, left to right. */
	static List<Integer> matchingSlots(List<String> hotbarNames, String fragment) {
		List<Integer> out = new ArrayList<>();
		String f = fragment.toLowerCase(Locale.ROOT);
		for (int i = 0; i < hotbarNames.size() && i < 9; i++) {
			String n = hotbarNames.get(i);
			if (n != null && n.toLowerCase(Locale.ROOT).contains(f)) out.add(i);
		}
		return out;
	}

	public static Component text(int ready, int total) {
		return Component.translatable("golemaddons.boneswap.hud", ready, total);
	}

	public static int[] size(Font font, Component text) {
		return new int[] {font.width(text) + PAD * 2, font.lineHeight + PAD * 2 - 1};
	}

	public static void draw(GuiGraphicsExtractor g, Font font, int x, int y, float scale, Component text, boolean allReady) {
		int[] size = size(font, text);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.fill(0, 0, size[0], size[1], 0x90101018);
		g.text(font, text, PAD, PAD, allReady ? 0xFF55FF55 : 0xFFE0B04A, true);
		g.pose().popMatrix();
	}
}
