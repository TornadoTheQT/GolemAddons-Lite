package com.golemaddons.mixin;

import com.golemaddons.memes.MemePack;
import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Meme pack sounds stream from the downloaded pack on disk instead of a resource pack; every other sound is untouched. */
@Mixin(SoundBufferLibrary.class)
abstract class SoundBufferLibraryMixin {
	@Inject(method = "getStream", at = @At("HEAD"), cancellable = true)
	private void golemaddons$memeStream(Identifier id, boolean looping, CallbackInfoReturnable<CompletableFuture<AudioStream>> cir) {
		if (!"golemaddons_memes".equals(id.getNamespace())) return;
		cir.setReturnValue(CompletableFuture.supplyAsync(() -> {
			try {
				return new JOrbisAudioStream(Files.newInputStream(MemePack.file(id.getPath())));
			} catch (IOException | IllegalArgumentException e) {
				throw new CompletionException(e);
			}
		}, Util.nonCriticalIoPool()));
	}
}
