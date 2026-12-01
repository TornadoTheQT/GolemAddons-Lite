package com.golemaddons.afk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class AfkSessionTest {
	private static final AfkSession.View MENU = new AfkSession.View(true, true, false);
	private static final AfkSession.View NO_MENU = new AfkSession.View(true, false, false);
	private static final AfkSession.View BETWEEN_WORLDS = new AfkSession.View(false, false, false);
	private static final AfkSession.View DISCONNECTED = new AfkSession.View(false, false, true);

	@Test
	void waitsForTheMenuThenAfks() {
		AfkSession s = new AfkSession(0);
		assertNull(s.tick(100, NO_MENU));
		assertEquals(AfkSession.State.WAITING_FOR_MENU, s.state());
		assertNull(s.tick(500, MENU));
		assertEquals(AfkSession.State.AFKING, s.state());
	}

	@Test
	void menuThatNeverOpensEndsTheSession() {
		AfkSession s = new AfkSession(0);
		assertNull(s.tick(AfkSession.MENU_TIMEOUT_MS, NO_MENU));
		assertEquals(AfkSession.Alert.NO_MENU, s.tick(AfkSession.MENU_TIMEOUT_MS + 1, NO_MENU));
		assertEquals(AfkSession.State.STOPPED, s.state());
	}

	@Test
	void warpAlertsOnceTheNextWorldLoads() {
		AfkSession s = new AfkSession(0);
		s.tick(10, MENU);
		assertNull(s.tick(20, BETWEEN_WORLDS), "no alert while the warp is still loading");
		assertEquals(AfkSession.Alert.MENU_CLOSED, s.tick(30, NO_MENU));
		assertNull(s.tick(40, NO_MENU), "only alerts once");
		assertEquals(AfkSession.State.STOPPED, s.state());
	}

	@Test
	void disconnectAlertsAndNeverReconnects() {
		AfkSession s = new AfkSession(0);
		s.tick(10, MENU);
		assertEquals(AfkSession.Alert.DISCONNECTED, s.tick(20, DISCONNECTED));
		assertEquals(AfkSession.State.STOPPED, s.state());
		assertNull(s.tick(60_000, DISCONNECTED));
		assertNull(s.tick(120_000, MENU), "a stopped session stays stopped");
		assertEquals(AfkSession.State.STOPPED, s.state());
	}
}
