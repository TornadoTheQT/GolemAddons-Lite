package com.golemaddons.memes;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantFloat;

/**
 * A meme pack sound, played through Minecraft's own sound engine (so the game's volume sliders apply) but from the
 * pack on disk: its location is {@code golemaddons_memes:<category>/<name>}, which {@code SoundBufferLibraryMixin}
 * streams from config/golemaddons/memes/sounds/.
 */
final class MemeSoundInstance extends AbstractSoundInstance {
	static final String NAMESPACE = "golemaddons_memes";

	MemeSoundInstance(String category, String name, float volume) {
		super(Identifier.fromNamespaceAndPath(NAMESPACE, category + "/" + name), SoundSource.MASTER, RandomSource.create());
		this.volume = volume;
		this.pitch = 1f;
		this.relative = true;
		this.attenuation = SoundInstance.Attenuation.NONE;
	}

	@Override
	public WeighedSoundEvents resolve(SoundManager manager) {
		// Streamed, never preloaded: memes are long and played rarely.
		this.sound = new Sound(identifier, ConstantFloat.of(1f), ConstantFloat.of(1f), 1, Sound.Type.FILE, true, false, 16);
		WeighedSoundEvents events = new WeighedSoundEvents(identifier, null);
		events.addSound(sound);
		return events;
	}
}
