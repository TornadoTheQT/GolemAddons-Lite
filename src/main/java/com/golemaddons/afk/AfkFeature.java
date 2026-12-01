package com.golemaddons.afk;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.config.ConfigManager;
import com.golemaddons.config.GolemConfig;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.lwjgl.glfw.GLFW;

/**
 * The AFK helper. Running /afk starts a session: a HUD counts the dragons it rewards. If the AFK menu closes without
 * you closing it, or the connection drops, the session ends and you are alerted (a chat line and a sound). Closing the
 * menu yourself (Escape or the inventory key, or clicking something in it) ends the session quietly.
 */
public final class AfkFeature {
	private static final AfkFeature INSTANCE = new AfkFeature();
	/** A click in the menu this recently means the menu closing was the player's doing. */
	private static final long USER_ACTION_MS = 3000;
	private static final List<String> DRAGONS = List.of("Old Dragon", "Protector Dragon", "Strong Dragon", "Unstable Dragon",
			"Wise Dragon", "Young Dragon", "Superior Dragon");

	private volatile GolemConfig.Afk settings = new GolemConfig.Afk();
	private final AfkTracker tracker = new AfkTracker();
	private AfkSession session;
	/** Shown on the disconnect screen after a session ended there; cleared by the next session. */
	private Component alertLine;
	private long userActionAt = Long.MIN_VALUE / 2;
	private long menuSeenAt = Long.MIN_VALUE / 2;

	private AfkFeature() {
	}

	public static AfkFeature instance() {
		return INSTANCE;
	}

	public void register(ConfigManager config) {
		config.addListener(c -> settings = c.afk.copy());
		ClientSendMessageEvents.COMMAND.register(command -> {
			if (!command.strip().equalsIgnoreCase("afk")) return;
			if (settings.enabled && !running()) start();
		});
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> hook(screen));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(GolemAddonsClient.MOD_ID, "afk_tracker"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.screen == null && !mc.options.hideGui) drawHud(g, mc);
		});
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(literal("gaafk")
				.then(literal("stop").executes(c -> {
					stop("golemaddons.afk.stopped.command");
					return 1;
				}))
				.then(literal("reset").executes(c -> {
					tracker.clear();
					message(Component.translatable("golemaddons.afk.reset"));
					return 1;
				}))
				.then(literal("status").executes(c -> {
					message(statusLine(Util.getMillis()));
					return 1;
				}))
				.then(literal("test")
						.then(literal("disconnect").executes(c -> test(this::testDisconnect)))
						.then(literal("lobby").executes(c -> test(this::testLobby)))
						.then(literal("reward").executes(c -> test(() -> testReward(null)))
								.then(argument("dragon", StringArgumentType.greedyString())
										.executes(c -> test(() -> testReward(StringArgumentType.getString(c, "dragon")))))))));
	}

	public boolean running() {
		return session != null && session.state() != AfkSession.State.STOPPED;
	}

	public AfkTracker tracker() {
		return tracker;
	}

	public AfkSession session() {
		return session;
	}

	private void start() {
		tracker.clear();
		session = new AfkSession(Util.getMillis());
		alertLine = null;
		message(Component.translatable("golemaddons.afk.started").withStyle(ChatFormatting.GREEN));
	}

	public void stop(String reasonKey) {
		if (!running()) return;
		session.stop();
		message(Component.translatable(reasonKey, tracker.total()).withStyle(ChatFormatting.YELLOW));
	}

	// ---- Each tick -------------------------------------------------------------------------------------------

	private void tick(Minecraft mc) {
		long now = Util.getMillis();
		boolean menuOpen = mc.screen instanceof AbstractContainerScreen<?> s && AfkTracker.isAfkMenu(s.getTitle().getString());
		if (menuOpen) {
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) mc.screen;
			if (now - menuSeenAt > 1500) tracker.menuOpened();
			menuSeenAt = now;
			if (running() || settings.hudAlways) {
				String got = tracker.observe(now, screen.getTitle().getString(), slots(screen));
				if (got != null && running()) message(Component.translatable("golemaddons.afk.reward", got, tracker.total()).withStyle(ChatFormatting.AQUA));
			}
		}
		if (!running()) return;

		GolemConfig.Afk s = settings;
		if (!s.enabled) {
			session.stop();
			return;
		}
		// The menu went away because of something the player did: they're awake, the session is over.
		if (!menuOpen && session.state() == AfkSession.State.AFKING && now - userActionAt < USER_ACTION_MS) {
			stop("golemaddons.afk.stopped.closed");
			return;
		}
		boolean inWorld = mc.level != null && mc.player != null && mc.getConnection() != null;
		boolean disconnected = mc.screen instanceof DisconnectedScreen;
		AfkSession.Alert alert = session.tick(now, new AfkSession.View(inWorld, menuOpen, disconnected));
		if (alert != null) {
			alertLine = Component.translatable(alert.key, tracker.total());
			message(alertLine.copy().withStyle(ChatFormatting.RED));
			if (s.alertSound) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.0f));
		}
	}

	private static List<AfkTracker.Slot> slots(AbstractContainerScreen<?> screen) {
		List<AfkTracker.Slot> out = new ArrayList<>();
		int size = screen.getMenu() instanceof ChestMenu chest ? chest.getContainer().getContainerSize() : screen.getMenu().slots.size();
		for (int i = 0; i < size && i < screen.getMenu().slots.size(); i++) {
			ItemStack stack = screen.getMenu().getSlot(i).getItem();
			if (stack.isEmpty()) continue;
			List<String> lore = new ArrayList<>();
			ItemLore itemLore = stack.get(DataComponents.LORE);
			if (itemLore != null) for (Component line : itemLore.lines()) lore.add(line.getString());
			out.add(new AfkTracker.Slot(stack.getHoverName().getString(), lore));
		}
		return out;
	}

	// ---- Screens ---------------------------------------------------------------------------------------------

	private void hook(Screen screen) {
		if (screen instanceof AbstractContainerScreen<?> menu && AfkTracker.isAfkMenu(menu.getTitle().getString())) {
			ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
				if (event.key() == GLFW.GLFW_KEY_ESCAPE || Minecraft.getInstance().options.keyInventory.matches(event)) {
					userActionAt = Util.getMillis();
				}
				return true;
			});
			ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
				userActionAt = Util.getMillis();
				return true;
			});
			ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> drawHud(g, Minecraft.getInstance()));
		} else if (screen instanceof DisconnectedScreen) {
			ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> {
				if (alertLine != null) g.centeredText(Minecraft.getInstance().font, alertLine, screen.width / 2, 12, 0xFFFF5555);
			});
		}
	}

	// ---- HUD -------------------------------------------------------------------------------------------------

	public void drawHud(GuiGraphicsExtractor g, Minecraft mc) {
		GolemConfig.Afk s = settings;
		if (!s.enabled || !s.showHud || (!running() && !s.hudAlways)) return;
		AfkHud.Model model = model(Util.getMillis());
		int[] size = AfkHud.size(mc.font, model);
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		int x = Math.round(s.hud.x * Math.max(0, sw - size[0] * s.hud.scale));
		int y = Math.round(s.hud.y * Math.max(0, sh - size[1] * s.hud.scale));
		AfkHud.draw(g, mc.font, x, y, s.hud.scale, model);
	}

	public AfkHud.Model model(long now) {
		AfkSession sess = session;
		boolean on = running();
		String elapsed = on ? AfkHud.elapsed(now - sess.startedAt()) : "";
		Component status;
		int color;
		if (!on) {
			status = Component.translatable("golemaddons.afk.status.off");
			color = 0xFF6A6A72;
		} else if (sess.state() == AfkSession.State.AFKING) {
			status = Component.translatable("golemaddons.afk.status.afk");
			color = 0xFF55FF55;
		} else {
			status = Component.translatable("golemaddons.afk.status.waiting");
			color = 0xFFE0B04A;
		}
		return new AfkHud.Model(elapsed, status, color, tracker.counts(), tracker.total(), tracker.credits());
	}

	private Component statusLine(long now) {
		AfkHud.Model m = model(now);
		return Component.translatable("golemaddons.afk.status.line", m.status(), m.total());
	}

	// ---- Test tools ------------------------------------------------------------------------------------------

	private int test(Runnable action) {
		if (!settings.testTools) {
			message(Component.translatable("golemaddons.afk.test.disabled").withStyle(ChatFormatting.RED));
			return 0;
		}
		Minecraft.getInstance().schedule(action);
		return 1;
	}

	/** Drops the connection the way a Wi-Fi cut does: the game shows "Disconnected" and the helper alerts you. */
	public void testDisconnect() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getConnection() == null) return;
		mc.getConnection().getConnection().disconnect(Component.translatable("golemaddons.afk.test.disconnect_reason"));
	}

	/** Closes the AFK menu as a warp would, so you can hear the alert. */
	public void testLobby() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		if (mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
	}

	public void testReward(String dragon) {
		String name = dragon == null || dragon.isBlank() ? DRAGONS.get((int) (Math.random() * DRAGONS.size())) : dragon.strip();
		tracker.count(name);
		message(Component.translatable("golemaddons.afk.reward", name, tracker.total()).withStyle(ChatFormatting.AQUA));
	}

	private static void message(Component text) {
		Minecraft mc = Minecraft.getInstance();
		mc.gui.getChat().addClientSystemMessage(Component.literal("[GolemAddons] ").withStyle(ChatFormatting.GRAY).append(text));
	}
}
