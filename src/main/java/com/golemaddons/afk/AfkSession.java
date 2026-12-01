package com.golemaddons.afk;

/**
 * One /afk session, as a pure state machine fed with what the game looks like each tick; tests drive it with a fake
 * clock.
 *
 * <p>When the AFK menu closes without you closing it (a warp, a lobby restart) or the connection drops, the session
 * ends and {@link #tick} returns an {@link Alert} so you can be told.
 */
public final class AfkSession {
	public enum State {
		/** /afk was just run; waiting for its menu to open. */
		WAITING_FOR_MENU,
		/** The AFK menu is open. */
		AFKING,
		STOPPED
	}

	/** Why a session ended without the player ending it. */
	public enum Alert {
		MENU_CLOSED("golemaddons.afk.alert.menu_closed"),
		DISCONNECTED("golemaddons.afk.alert.disconnected"),
		NO_MENU("golemaddons.afk.alert.no_menu");

		public final String key;

		Alert(String key) {
			this.key = key;
		}
	}

	/** What the game looks like right now. */
	public record View(boolean inWorld, boolean afkMenuOpen, boolean disconnected) {
	}

	static final long MENU_TIMEOUT_MS = 8_000;

	private final long startedAt;
	private State state = State.WAITING_FOR_MENU;

	public AfkSession(long now) {
		this.startedAt = now;
	}

	public State state() {
		return state;
	}

	public long startedAt() {
		return startedAt;
	}

	public void stop() {
		state = State.STOPPED;
	}

	/** Advances the session; returns an alert when it just ended on its own, else null. */
	public Alert tick(long now, View view) {
		if (state == State.STOPPED) return null;
		if (view.disconnected()) {
			state = State.STOPPED;
			return Alert.DISCONNECTED;
		}
		switch (state) {
			case WAITING_FOR_MENU -> {
				if (view.afkMenuOpen()) {
					state = State.AFKING;
				} else if (view.inWorld() && now - startedAt > MENU_TIMEOUT_MS) {
					state = State.STOPPED;
					return Alert.NO_MENU;
				}
			}
			case AFKING -> {
				// Between worlds (a warp in progress) the menu is gone too: wait until the next world has loaded.
				if (!view.afkMenuOpen() && view.inWorld()) {
					state = State.STOPPED;
					return Alert.MENU_CLOSED;
				}
			}
			default -> {
			}
		}
		return null;
	}
}
