package com.golemaddons.ui;

import com.golemaddons.theme.ModTheme;
import com.golemaddons.theme.Palette;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * The hub's theme picker: the current theme's swatches and name. Click (or Enter) for the next theme, right-click
 * for the previous, or scroll over it.
 */
final class ThemePill extends AbstractButton {
	static final int SWATCH = 6;
	private final float scale;
	private final int unitW;
	private final int unitH;
	private final ModTheme theme;
	private final Consumer<ModTheme> onPick;
	private final long[] lastFrame = new long[1];
	private float hover;

	ThemePill(HubCanvas canvas, float ux, float uy, int unitW, int unitH, ModTheme theme, Consumer<ModTheme> onPick) {
		super(Math.round(canvas.x(ux)), Math.round(canvas.y(uy)), canvas.size(unitW), canvas.size(unitH),
				Component.translatable("golemaddons.hub.theme", Component.translatable(theme.key())));
		this.scale = canvas.scale();
		this.unitW = unitW;
		this.unitH = unitH;
		this.theme = theme;
		this.onPick = onPick;
	}

	/** Width in canvas units for the widest label. */
	static int width(net.minecraft.client.gui.Font font) {
		int w = 0;
		for (ModTheme t : ModTheme.values()) w = Math.max(w, font.width(Component.translatable("golemaddons.hub.theme", Component.translatable(t.key()))));
		return w + 3 * (SWATCH + 1) + 12;
	}

	private void step(int by) {
		ModTheme[] all = ModTheme.values();
		onPick.accept(all[Math.floorMod(theme.ordinal() + by, all.length)]);
	}

	@Override
	public void onPress(InputWithModifiers input) {
		step(1);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 1 && active && visible && isMouseOver(event.x(), event.y())) {
			playDownSound(Minecraft.getInstance().getSoundManager());
			step(-1);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!isMouseOver(mouseX, mouseY) || scrollY == 0) return false;
		step(scrollY < 0 ? 1 : -1);
		return true;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		hover = UiAnim.approach(hover, isHoveredOrFocused() ? 1f : 0f, UiAnim.tick(lastFrame), 14f);
		Palette p = theme.palette;
		g.pose().pushMatrix();
		g.pose().translate(getX(), getY());
		g.pose().scale(scale, scale);
		g.fill(0, 0, unitW, unitH, UiText.lerpColor(UiText.SURFACE & 0x90FFFFFF, UiText.SURFACE_HOVER & 0xC0FFFFFF, hover));
		g.outline(0, 0, unitW, unitH, UiText.withAlpha(UiText.lerpColor(UiText.ACCENT, UiText.ACCENT_2, hover), 0.6f + 0.4f * hover));
		int sy = (unitH - SWATCH) / 2;
		int[] colors = {p.accent(), p.accent2(), p.gold()};
		for (int i = 0; i < colors.length; i++) {
			int sx = 4 + i * (SWATCH + 1);
			g.fill(sx, sy, sx + SWATCH, sy + SWATCH, colors[i] | 0xFF000000);
		}
		g.text(Minecraft.getInstance().font, getMessage(), 4 + 3 * (SWATCH + 1) + 3, 3, UiText.lerpColor(UiText.GRAY, UiText.WHITE, hover));
		g.pose().popMatrix();
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
