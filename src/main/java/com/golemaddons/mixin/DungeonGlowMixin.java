package com.golemaddons.mixin;

import com.golemaddons.dungeon.HigherOrLower;
import com.golemaddons.dungeon.RoomGlow;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Whether a mob is drawn glowing in a dungeon: the blazes Higher or Lower picked out always; others by Room Glow. */
@Mixin(Minecraft.class)
abstract class DungeonGlowMixin {
	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void golemaddons$dungeonGlow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (HigherOrLower.glowColour(entity) != null) {
			cir.setReturnValue(true);
			return;
		}
		Boolean glows = RoomGlow.glows(entity);
		if (glows != null) cir.setReturnValue(glows);
	}
}
