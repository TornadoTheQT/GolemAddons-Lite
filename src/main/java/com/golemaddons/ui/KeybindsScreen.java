package com.golemaddons.ui;

import com.golemaddons.config.GolemConfig;
import com.golemaddons.keybind.CommandBinds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.lwjgl.glfw.GLFW;

/** Command keybinds: a list of key → command rows the player can add, rebind, edit and remove. */
final class KeybindsScreen extends EditorScreen {
	private static final int ROW = 20;
	private static final int KEY_W = 112;
	private static final int ON_W = 34;

	/** Row whose key is being chosen, or -1. Survives rebuilds (adding a row rebuilds the page). */
	private int listening = -1;
	private int emptyY = -1;
	private int hintY;

	KeybindsScreen(Screen parent) {
		super(Component.translatable("golemaddons.keybinds.title"), parent);
	}

	@Override
	protected void build() {
		GolemConfig.Keybinds k = working.keybinds;
		int panelW = maxContentWidth(460);
		int inner = panelW - 2 * PANEL_PAD - 2;
		int half = (inner - GAP * 2) / 2;
		int px = (width - panelW) / 2;
		int ix = px + PANEL_PAD + 2;
		int rx = ix + inner - half;
		int rows = Math.max(1, k.binds.size());
		int panelH = PANEL_LABEL + 2 + (ROW + 6) + rows * (ROW + 4) + PANEL_PAD;
		int y = centeredTop(panelH + 24);
		panels.add(new Panel(px, y, panelW, panelH, Component.translatable("golemaddons.keybinds.panel")));
		int rowY = y + PANEL_LABEL + 2;
		addRenderableWidget(GolemCycle.onOffBuilder(k.enabled)
				.withTooltip(v -> Tooltip.create(Component.translatable("golemaddons.keybinds.enabled.tooltip")))
				.create(ix, rowY, half, ROW, Component.translatable("golemaddons.keybinds.enabled"), (b, v) -> k.enabled = v));
		boolean full = k.binds.size() >= GolemConfig.Keybinds.MAX_BINDS;
		GolemButton add = addRenderableWidget(GolemButton.builder(Component.translatable("golemaddons.keybinds.add"), b -> {
			if (k.binds.size() >= GolemConfig.Keybinds.MAX_BINDS) return;
			k.binds.add(new GolemConfig.Keybinds.Bind());
			listening = k.binds.size() - 1;
			rebuildWidgets();
		}).tooltip(Tooltip.create(Component.translatable(full ? "golemaddons.keybinds.full" : "golemaddons.keybinds.add.tooltip",
				GolemConfig.Keybinds.MAX_BINDS))).bounds(rx, rowY, half, ROW).build());
		add.active = !full;
		rowY += ROW + 6;

		emptyY = k.binds.isEmpty() ? rowY + 6 : -1;
		int keyW = Math.min(KEY_W, inner / 3);
		int cmdX = ix + ON_W + GAP * 2 + keyW + GAP * 2;
		int cmdW = Math.max(40, ix + inner - ROW - GAP * 2 - cmdX);
		for (int i = 0; i < k.binds.size(); i++) {
			GolemConfig.Keybinds.Bind bind = k.binds.get(i);
			final int index = i;
			GolemButton on = addRenderableWidget(GolemButton.builder(onLabel(bind.enabled), b -> {
				bind.enabled = !bind.enabled;
				b.setMessage(onLabel(bind.enabled));
			}).tooltip(Tooltip.create(Component.translatable("golemaddons.keybinds.row.enabled.tooltip"))).bounds(ix, rowY, ON_W, ROW).build());
			on.setMessage(onLabel(bind.enabled));

			GolemButton key = addRenderableWidget(GolemButton.builder(keyLabel(bind, index), b -> {
				listening = listening == index ? -1 : index;
				rebuildWidgets();
			}).bounds(ix + ON_W + GAP * 2, rowY, keyW, ROW).build());
			String conflict = conflict(bind);
			key.setTooltip(Tooltip.create(conflict == null ? Component.translatable("golemaddons.keybinds.key.tooltip")
					: Component.translatable("golemaddons.keybinds.key.conflict", Component.translatable(conflict))));

			GolemEditBox cmd = addRenderableWidget(new GolemEditBox(font, cmdX, rowY, cmdW, ROW, Component.translatable("golemaddons.keybinds.command")));
			cmd.setMaxLength(GolemConfig.Keybinds.MAX_COMMAND);
			cmd.setValue(bind.command);
			cmd.setHint(Component.translatable("golemaddons.keybinds.command.hint"));
			cmd.setTooltip(Tooltip.create(Component.translatable("golemaddons.keybinds.command.tooltip", CommandBinds.MAX_COMMANDS)));
			cmd.setResponder(v -> bind.command = v);

			addRenderableWidget(GolemButton.builder(Component.literal("✖").withColor(UiText.RED & 0xFFFFFF), b -> {
				k.binds.remove(index);
				if (listening == index) listening = -1;
				else if (listening > index) listening--;
				rebuildWidgets();
			}).tooltip(Tooltip.create(Component.translatable("golemaddons.keybinds.remove"))).bounds(ix + inner - ROW, rowY, ROW, ROW).build());
			rowY += ROW + 4;
		}
		hintY = y + panelH + 5;
		addFooter(saveButton(), cancelButton());
	}

	private static Component onLabel(boolean on) {
		return Component.translatable(on ? "golemaddons.keybinds.on" : "golemaddons.keybinds.off")
				.withColor((on ? UiText.GREEN : UiText.GRAY) & 0xFFFFFF);
	}

	private Component keyLabel(GolemConfig.Keybinds.Bind bind, int index) {
		if (listening == index) return Component.translatable("golemaddons.keybinds.listening").withColor(UiText.YELLOW & 0xFFFFFF);
		InputConstants.Key key = parse(bind.key);
		if (key.equals(InputConstants.UNKNOWN)) return Component.translatable("golemaddons.keybinds.unbound").withColor(UiText.GRAY & 0xFFFFFF);
		MutableComponent label = Component.literal(CommandBinds.modifierPrefix(bind.ctrl, bind.shift, bind.alt)).append(key.getDisplayName());
		return conflict(bind) != null ? label.withColor(UiText.YELLOW & 0xFFFFFF) : label;
	}

	/** Name key of a Minecraft keybind on the same key (only when no modifier makes this bind distinct), or null. */
	private String conflict(GolemConfig.Keybinds.Bind bind) {
		if (bind.ctrl || bind.shift || bind.alt || parse(bind.key).equals(InputConstants.UNKNOWN)) return null;
		for (KeyMapping m : minecraft.options.keyMappings) {
			if (!m.isUnbound() && m.saveString().equals(bind.key)) return m.getName();
		}
		return null;
	}

	private static InputConstants.Key parse(String name) {
		try {
			return InputConstants.getKey(name);
		} catch (RuntimeException e) {
			return InputConstants.UNKNOWN;
		}
	}

	private void bind(InputConstants.Key key, int modifiers) {
		GolemConfig.Keybinds k = working.keybinds;
		if (listening >= 0 && listening < k.binds.size()) {
			GolemConfig.Keybinds.Bind b = k.binds.get(listening);
			b.key = key.getName();
			boolean unbound = key.equals(InputConstants.UNKNOWN);
			// Cmd on a Mac counts as Ctrl, matching how the keybind is checked in game.
			b.ctrl = !unbound && (modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0;
			b.shift = !unbound && (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
			b.alt = !unbound && (modifiers & GLFW.GLFW_MOD_ALT) != 0;
		}
		listening = -1;
		rebuildWidgets();
	}

	private static boolean isModifier(int key) {
		return key == GLFW.GLFW_KEY_LEFT_CONTROL || key == GLFW.GLFW_KEY_RIGHT_CONTROL || key == GLFW.GLFW_KEY_LEFT_SHIFT
				|| key == GLFW.GLFW_KEY_RIGHT_SHIFT || key == GLFW.GLFW_KEY_LEFT_ALT || key == GLFW.GLFW_KEY_RIGHT_ALT
				|| key == GLFW.GLFW_KEY_LEFT_SUPER || key == GLFW.GLFW_KEY_RIGHT_SUPER;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (listening >= 0) {
			// Wait for the real key when a modifier is pressed first (Ctrl, then G).
			if (isModifier(event.key())) return true;
			// Escape clears the key instead of closing the screen.
			if (event.key() == InputConstants.KEY_ESCAPE) bind(InputConstants.UNKNOWN, 0);
			else bind(InputConstants.getKey(event), event.modifiers());
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (listening >= 0) {
			// Middle and side buttons can be bound; left/right click just stops choosing.
			if (event.button() >= GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
				bind(InputConstants.Type.MOUSE.getOrCreate(event.button()), event.modifiers());
				return true;
			}
			listening = -1;
			rebuildWidgets();
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		if (emptyY >= 0) graphics.centeredText(font, Component.translatable("golemaddons.keybinds.empty"), width / 2, emptyY, UiText.GRAY);
		graphics.centeredText(font, Component.translatable("golemaddons.keybinds.hint"), width / 2, hintY, UiText.DARK_GRAY);
	}
}
