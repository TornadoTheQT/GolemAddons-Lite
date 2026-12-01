package com.golemaddons.autosell;

import com.golemaddons.config.ConfigManager;
import com.golemaddons.mixin.AbstractContainerScreenAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;

/**
 * Sell highlights: on the sell screen, every stack your Mining, Dragon and Pet Seller picks select is outlined, and a
 * line beside the GUI counts them.
 *
 * <p>The quick-sell key runs the shop command, so the sell screen opens.
 */
public final class AutoSellFeature {
	private static final int GAP = 4;
	private static final int COUNT_REFRESH_TICKS = 5;
	private static final int FILL = 0x5533DD77;
	private static final int OUTLINE = 0xFF33DD77;

	private final KeyMapping quickSellKey;
	private AutoSellRules rules = AutoSellRules.DISABLED;
	/** Normalized quick-sell command; "" when off, null when invalid. */
	private String quickCommand = "";

	public AutoSellFeature(KeyMapping.Category category) {
		this.quickSellKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.golemaddons.quicksell", InputConstants.Type.KEYSYM, InputConstants.KEY_I, category));
	}

	public KeyMapping quickSellKey() {
		return quickSellKey;
	}

	public void register(ConfigManager config) {
		config.addListener(c -> {
			rules = AutoSellRules.from(c);
			quickCommand = QuickSellCommand.normalize(c.selling.quickSellCommand);
		});
		ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
		ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
			if (screen instanceof AbstractContainerScreen<?> container
					&& InventoryScan.isCandidateScreen(screen)
					&& rules.isSellScreenTitle(screen.getTitle().getString())) {
				attach(mc, container);
			}
		});
	}

	private void attach(Minecraft mc, AbstractContainerScreen<?> screen) {
		AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
		Highlights view = new Highlights();
		view.refresh(mc, screen, rules);

		ScreenEvents.afterTick(screen).register(s -> {
			if (++view.ticks % COUNT_REFRESH_TICKS == 0) view.refresh(mc, screen, rules);
		});
		ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> {
			int left = pos.golemaddons$getLeftPos();
			int top = pos.golemaddons$getTopPos();
			for (int index : view.slots) {
				if (index < 0 || index >= screen.getMenu().slots.size()) continue;
				Slot slot = screen.getMenu().getSlot(index);
				int x = left + slot.x;
				int y = top + slot.y;
				graphics.fill(x, y, x + 16, y + 16, FILL);
				graphics.outline(x - 1, y - 1, 18, 18, OUTLINE);
			}
			var font = Screens.getFont(s);
			int right = left + pos.golemaddons$getImageWidth();
			int textW = font.width(view.status);
			boolean fitsRight = right + GAP + textW <= screen.width;
			int x = fitsRight ? right + GAP : Math.max(0, left);
			int y = fitsRight ? top : Math.max(0, top - 11);
			graphics.text(font, view.status, x, y, 0xFFFFFFFF, true);
		});
	}

	/** What one open sell screen currently highlights. */
	private static final class Highlights {
		List<Integer> slots = List.of();
		Component status = Component.empty();
		int ticks;

		void refresh(Minecraft mc, AbstractContainerScreen<?> screen, AutoSellRules rules) {
			slots = mc.player == null ? List.of() : InventoryScan.sellableSlots(screen.getMenu(), mc.player, rules);
			status = rules.sellsNothing() ? Component.translatable("golemaddons.autosell.button.no_rules")
					: !slots.isEmpty() ? Component.translatable("golemaddons.autosell.highlight.count", slots.size())
					: Component.translatable("golemaddons.autosell.button.nothing");
		}
	}

	private void onEndTick(Minecraft mc) {
		while (quickSellKey.consumeClick()) {
			runShopCommand(mc);
		}
	}

	/** Runs the shop command. */
	private void runShopCommand(Minecraft mc) {
		if (mc.player == null || mc.screen != null) {
			return;
		}
		if (quickCommand == null) {
			chat(mc, Component.translatable("golemaddons.quick.error.command").withStyle(ChatFormatting.YELLOW));
			return;
		}
		if (quickCommand.isEmpty()) {
			chat(mc, Component.translatable("golemaddons.quick.error.off").withStyle(ChatFormatting.YELLOW));
			return;
		}
		mc.player.connection.sendCommand(quickCommand);
	}

	private static void chat(Minecraft mc, Component message) {
		if (mc.player != null) {
			mc.gui.getChat().addClientSystemMessage(Component.literal("[GolemAddons] ").withStyle(ChatFormatting.GRAY).append(message));
		}
	}
}
