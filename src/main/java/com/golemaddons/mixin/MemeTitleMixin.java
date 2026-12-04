package com.golemaddons.mixin;

import com.golemaddons.rift.MemeMode;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Titles the server shows you: "A Special Zealot has spawned nearby!" is how it announces your spawn. */
@Mixin(Gui.class)
abstract class MemeTitleMixin {
	@Inject(method = "setTitle", at = @At("HEAD"))
	private void golemaddons$title(Component title, CallbackInfo ci) {
		MemeMode.onTitle(title);
	}

	@Inject(method = "setSubtitle", at = @At("HEAD"))
	private void golemaddons$subtitle(Component subtitle, CallbackInfo ci) {
		MemeMode.onTitle(subtitle);
	}
}
