package com.golemaddons.dungeon.lib;

import com.golemaddons.GolemAddonsClient;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.network.chat.Component;

/**
 * Server chat lines for dungeon features. Lines the chat cleaner hides still arrive (through the cancelled event),
 * so hiding a message never breaks a feature that reads it.
 */
public final class Chat {
	public record Line(Component component, String text) {
	}

	@FunctionalInterface
	public interface Listener {
		void onLine(Line line);
	}

	private static final List<Listener> LISTENERS = new ArrayList<>();
	private static boolean ready;

	private Chat() {
	}

	public static void init() {
		if (ready) return;
		ready = true;
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) dispatch(message);
		});
		ClientReceiveMessageEvents.GAME_CANCELED.register((message, overlay) -> {
			if (!overlay) dispatch(message);
		});
	}

	private static void dispatch(Component message) {
		if (LISTENERS.isEmpty()) return;
		Line line = new Line(message, Text.plain(message));
		for (Listener l : LISTENERS) {
			try {
				l.onLine(line);
			} catch (RuntimeException e) {
				GolemAddonsClient.LOGGER.error("Dungeon chat listener failed on '{}'", line.text, e);
			}
		}
	}

	public static void listen(Listener listener) {
		LISTENERS.add(listener);
	}
}
