package com.golemaddons.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Caps the frame rate while a GolemAddons menu is open. In a world, menus run at the player's own limit, often
 * unlimited; our menus draw full-screen layers (blur, tints, particles), and at over a thousand frames a second that
 * floods the GPU queue on some Windows drivers, so the picture and even the mouse cursor update a few times a second
 * while the FPS counter still reads high. A menu needs no more than this; gameplay is untouched.
 */
@Mixin(FramerateLimitTracker.class)
abstract class MenuFramerateMixin {
	private static final int MENU_LIMIT = 120;

	@Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
	private void golemaddons$capInMenus(CallbackInfoReturnable<Integer> cir) {
		var screen = Minecraft.getInstance().screen;
		if (screen != null && screen.getClass().getName().startsWith("com.golemaddons.") && cir.getReturnValueI() > MENU_LIMIT) {
			cir.setReturnValue(MENU_LIMIT);
		}
	}
}
