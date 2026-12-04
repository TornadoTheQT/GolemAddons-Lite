package com.golemaddons.mixin;

import com.golemaddons.rift.MemeMode;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server's damage events, for Meme Mode to know which mobs you hurt, with a bolt as much as a sword. */
@Mixin(ClientPacketListener.class)
abstract class MemeSignalsMixin {
	// TAIL: the handler first hops to the game thread, so this runs once, there.
	@Inject(method = "handleDamageEvent", at = @At("TAIL"))
	private void golemaddons$damage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
		MemeMode.onDamage(packet.entityId(), packet.sourceCauseId(), packet.sourceDirectId());
	}
}
