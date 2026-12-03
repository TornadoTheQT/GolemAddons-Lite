package com.golemaddons.mixin;

import com.golemaddons.dungeon.HigherOrLower;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The blazes to kill next glow in the solver's colours, not the white every mob gets. */
@Mixin(Entity.class)
abstract class DungeonGlowColourMixin {
	@Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
	private void golemaddons$solverColour(CallbackInfoReturnable<Integer> cir) {
		Integer colour = HigherOrLower.glowColour((Entity) (Object) this);
		if (colour != null) cir.setReturnValue(colour);
	}
}
