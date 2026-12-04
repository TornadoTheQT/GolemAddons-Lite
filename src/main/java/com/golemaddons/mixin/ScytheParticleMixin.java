package com.golemaddons.mixin;

import com.golemaddons.combat.ScytheBeam;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hides the Glacial Scythe's ice particles (the ones listed in its settings) before they're made. */
@Mixin(ParticleEngine.class)
abstract class ScytheParticleMixin {
	@Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
	private void golemaddons$scythe(ParticleOptions particle, double x, double y, double z, double vx, double vy, double vz,
			CallbackInfoReturnable<Particle> cir) {
		if (ScytheBeam.hides(particle, x, y, z)) cir.setReturnValue(null);
	}
}
