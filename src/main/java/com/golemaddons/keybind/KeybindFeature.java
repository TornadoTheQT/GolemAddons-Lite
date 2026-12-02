package com.golemaddons.keybind;

import com.golemaddons.config.ConfigManager;
import com.golemaddons.config.GolemConfig;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

/**
 * Runs the player's command keybinds. Keys are polled each tick (binds are user-defined, so they aren't registered
 * KeyMappings) and fire once per press, only in-game with no screen open, so typing in chat never triggers them.
 */
public final class KeybindFeature {
	/** Minimum time between two runs of the same bind. */
	private static final long COOLDOWN_MS = 400;
	/** Ticks between the commands of one bind, to stay under server spam limits. */
	private static final int COMMAND_SPACING_TICKS = 4;

	private static final KeybindFeature INSTANCE = new KeybindFeature();

	private ConfigManager config;
	private final Map<GolemConfig.Keybinds.Bind, Boolean> wasDown = new HashMap<>();
	private final Map<GolemConfig.Keybinds.Bind, Long> lastRun = new HashMap<>();
	private final ArrayDeque<String> queue = new ArrayDeque<>();
	private int queueDelay;

	private KeybindFeature() {
	}

	public static KeybindFeature instance() {
		return INSTANCE;
	}

	public void register(ConfigManager config) {
		this.config = config;
		config.addListener(c -> {
			wasDown.clear();
			lastRun.clear();
		});
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void tick(Minecraft mc) {
		if (mc.player == null || mc.getConnection() == null) {
			queue.clear();
			wasDown.clear();
			return;
		}
		drainQueue(mc);
		GolemConfig.Keybinds k = config.get().keybinds;
		if (!k.enabled || k.binds.isEmpty()) return;
		boolean inGame = mc.screen == null && mc.isWindowActive();
		long window = mc.getWindow().handle();
		boolean ctrl = down(window, GLFW.GLFW_KEY_LEFT_CONTROL) || down(window, GLFW.GLFW_KEY_RIGHT_CONTROL)
				|| down(window, GLFW.GLFW_KEY_LEFT_SUPER) || down(window, GLFW.GLFW_KEY_RIGHT_SUPER);
		boolean shift = down(window, GLFW.GLFW_KEY_LEFT_SHIFT) || down(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
		boolean alt = down(window, GLFW.GLFW_KEY_LEFT_ALT) || down(window, GLFW.GLFW_KEY_RIGHT_ALT);
		long now = Util.getMillis();
		for (GolemConfig.Keybinds.Bind b : k.binds) {
			boolean isDown = b.enabled && pressed(window, b.key);
			boolean was = wasDown.getOrDefault(b, false);
			wasDown.put(b, isDown);
			if (!isDown || was || !inGame) continue;
			if (!CommandBinds.modifiersMatch(b.ctrl, b.shift, b.alt, ctrl, shift, alt)) continue;
			if (now - lastRun.getOrDefault(b, 0L) < COOLDOWN_MS) continue;
			List<String> commands = CommandBinds.commands(b.command);
			if (commands.isEmpty()) continue;
			lastRun.put(b, now);
			queue.addAll(commands);
		}
		drainQueue(mc);
	}

	private void drainQueue(Minecraft mc) {
		if (queueDelay > 0) {
			queueDelay--;
			return;
		}
		String next = queue.poll();
		if (next == null) return;
		// sendCommand also reaches client-side commands (Fabric intercepts it), e.g. /gaafk.
		mc.getConnection().sendCommand(next);
		queueDelay = COMMAND_SPACING_TICKS;
	}

	private static boolean pressed(long window, String name) {
		InputConstants.Key key;
		try {
			key = InputConstants.getKey(name);
		} catch (RuntimeException e) {
			return false;
		}
		if (key.equals(InputConstants.UNKNOWN)) return false;
		if (key.getType() == InputConstants.Type.MOUSE) {
			return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
		}
		if (key.getType() == InputConstants.Type.KEYSYM) return down(window, key.getValue());
		return false;
	}

	private static boolean down(long window, int key) {
		return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
	}
}
