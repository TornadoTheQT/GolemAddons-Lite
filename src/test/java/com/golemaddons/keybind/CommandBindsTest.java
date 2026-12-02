package com.golemaddons.keybind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CommandBindsTest {
	@Test
	void splitsTrimsAndStripsSlashes() {
		assertEquals(List.of("warp hub", "pets"), CommandBinds.commands(" /warp hub ;  //pets ; ; "));
	}

	@Test
	void emptyAndNull() {
		assertTrue(CommandBinds.commands(null).isEmpty());
		assertTrue(CommandBinds.commands("  ;/ ; ").isEmpty());
	}

	@Test
	void capsCommandsPerPress() {
		assertEquals(CommandBinds.MAX_COMMANDS, CommandBinds.commands("a;b;c;d;e;f;g").size());
	}

	@Test
	void dropsControlAndSectionCharacters() {
		assertEquals(List.of("say hi"), CommandBinds.commands("/say \u0007h§i"));
	}

	@Test
	void modifiersMustMatchExactly() {
		assertTrue(CommandBinds.modifiersMatch(true, false, false, true, false, false));
		assertFalse(CommandBinds.modifiersMatch(false, false, false, true, false, false));
		assertFalse(CommandBinds.modifiersMatch(true, true, false, true, false, false));
		assertEquals("Ctrl + Alt + ", CommandBinds.modifierPrefix(true, false, true));
	}
}
