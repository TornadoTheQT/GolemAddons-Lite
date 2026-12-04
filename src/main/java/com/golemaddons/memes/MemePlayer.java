package com.golemaddons.memes;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.theme.Palette;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Plays a meme from the pack: a random sound of a category through the game's sound engine, and one of the GIFs that
 * fit it animating on screen for as long as the sound lasts. Call {@link #play} from anywhere on the client thread.
 *
 * <p>A GIF is decoded off the render thread into one texture (all its frames side by side) and uploaded when ready;
 * only the GIF on screen is kept in video memory.
 */
public final class MemePlayer {
	/** Longest and shortest time a GIF stays up, whatever its sound's length. */
	private static final long MAX_SHOW_MS = 8_000, MIN_SHOW_MS = 1_800, FADE_IN_MS = 150, FADE_OUT_MS = 300;
	/** Largest texture side the frames are packed into. */
	private static final int ATLAS = 4096;

	/** A decoded GIF on the GPU: its frames in a grid, and when each shows. */
	private record Sheet(Identifier id, int frameW, int frameH, int cols, int texW, int texH, GifFrames timing, int[] frameOf) {
	}

	private static final Random RANDOM = new Random();
	private static MemeSoundInstance sound;
	private static MemeManifest.Pick shown;
	private static long shownAt, showMs;
	private static Sheet sheet;
	/** Bumped on every play, so a slow decode of an older pick is thrown away. */
	private static int generation;

	private MemePlayer() {
	}

	/** Whether the pack has anything to play in this category. */
	public static boolean has(String category) {
		return MemePack.manifest().pick(category, RANDOM, MemePack::ready) != null;
	}

	/**
	 * Plays a random meme of the category: its sound at {@code volume} (0 for none) and, with {@code visual}, its GIF.
	 * Stops the one before. Returns false when the pack has nothing ready for the category.
	 */
	public static boolean play(String category, float volume, boolean visual) {
		MemeManifest.Pick pick = MemePack.manifest().pick(category, RANDOM, MemePack::ready);
		if (pick == null) return false;
		Minecraft mc = Minecraft.getInstance();
		if (sound != null) mc.getSoundManager().stop(sound);
		sound = null;
		if (volume > 0f) {
			sound = new MemeSoundInstance(category, pick.sound().id(), Math.clamp(volume, 0f, 1f));
			mc.getSoundManager().play(sound);
		}
		int gen = ++generation;
		shown = null;
		if (visual && pick.gif() != null) {
			shown = pick;
			shownAt = Util.getMillis();
			showMs = Math.clamp(pick.sound().durationMs(), MIN_SHOW_MS, MAX_SHOW_MS);
			load(pick, gen);
		}
		return true;
	}

	/** Stops whatever is playing. */
	public static void stop() {
		Minecraft mc = Minecraft.getInstance();
		if (sound != null) mc.getSoundManager().stop(sound);
		sound = null;
		shown = null;
		generation++;
		release();
	}

	/** The texture a pick's GIF lives at: by category too, since two categories may use the same GIF name. */
	private static String key(MemeManifest.Pick p) {
		return "meme_gif/" + p.category() + "/" + p.gif().id();
	}

	private static void load(MemeManifest.Pick pick, int gen) {
		MemeManifest.Gif gif = pick.gif();
		if (sheet != null && sheet.id.getPath().equals(key(pick))) return; // already on the GPU
		CompletableFuture.supplyAsync(() -> {
			try (InputStream in = Files.newInputStream(MemePack.file(gif.asset().file()))) {
				return pack(GifFrames.read(in));
			} catch (IOException | RuntimeException e) {
				GolemAddonsClient.LOGGER.warn("Couldn't read meme GIF {}", gif.asset().file(), e);
				return null;
			}
		}, Util.backgroundExecutor()).thenAcceptAsync(packed -> {
			if (packed == null) return;
			if (gen != generation) {
				packed.image.close(); // something else is showing by now
				return;
			}
			release();
			Identifier id = Identifier.fromNamespaceAndPath(GolemAddonsClient.MOD_ID, key(pick));
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "GolemAddons meme " + gif.id(), packed.image));
			sheet = new Sheet(id, packed.frameW, packed.frameH, packed.cols, packed.image.getWidth(), packed.image.getHeight(), packed.frames, packed.frameOf);
		}, Minecraft.getInstance());
	}

	private record Packed(NativeImage image, int frameW, int frameH, int cols, GifFrames frames, int[] frameOf) {
	}

	/** All frames in one image, a grid of {@code cols}; frames past what fits are skipped evenly. */
	static Packed pack(GifFrames f) {
		int w = f.width(), h = f.height(), n = f.frames().size();
		int fits = Math.max(1, (ATLAS / w) * (ATLAS / h));
		int step = (n + fits - 1) / fits;
		int kept = (n + step - 1) / step;
		int cols = Math.max(1, Math.min(kept, ATLAS / w));
		int rows = (kept + cols - 1) / cols;
		NativeImage img = new NativeImage(cols * w, rows * h, true);
		int[] frameOf = new int[n];
		for (int k = 0; k < kept; k++) {
			int[] px = f.frames().get(k * step);
			int ox = (k % cols) * w, oy = (k / cols) * h;
			for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) img.setPixel(ox + x, oy + y, px[y * w + x]);
		}
		for (int i = 0; i < n; i++) frameOf[i] = Math.min(kept - 1, i / step);
		return new Packed(img, w, h, cols, f, frameOf);
	}

	private static void release() {
		if (sheet != null) Minecraft.getInstance().getTextureManager().release(sheet.id);
		sheet = null;
	}

	/**
	 * Draws the GIF centred under {@code top} (GUI pixels), at most a third of the screen tall. Called from the HUD every
	 * frame; nothing to do when no meme is showing.
	 */
	public static void draw(GuiGraphicsExtractor g, int top, int room) {
		MemeManifest.Pick pick = shown;
		if (pick == null) return;
		long age = Util.getMillis() - shownAt;
		if (age > showMs) {
			shown = null;
			release();
			return;
		}
		Sheet s = sheet;
		if (s == null || !s.id.getPath().equals(key(pick))) return; // still decoding
		float alpha = Math.min(Math.clamp(age / (float) FADE_IN_MS, 0f, 1f), Math.clamp((showMs - age) / (float) FADE_OUT_MS, 0f, 1f));
		float pop = 0.85f + 0.15f * Math.clamp(age / (float) FADE_IN_MS, 0f, 1f);
		// As tall as the room it's given (clear of the server's titles and the hotbar), at most a third of the screen.
		int maxH = Math.min(room, Math.min(g.guiHeight() / 3, 160));
		if (maxH < 16) return;
		float scale = Math.min(maxH / (float) s.frameH, (g.guiWidth() * 0.5f) / s.frameW) * pop;
		int frame = s.frameOf[s.timing.frameAt(age)];
		int u = (frame % s.cols) * s.frameW, v = (frame / s.cols) * s.frameH;
		float drawW = s.frameW * scale;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f - drawW / 2f, top);
		g.pose().scale(scale, scale);
		g.blit(RenderPipelines.GUI_TEXTURED, s.id, 0, 0, u, v, s.frameW, s.frameH, s.texW, s.texH, Palette.alpha(0xFFFFFFFF, alpha));
		g.pose().popMatrix();
	}

	/** Whether a GIF is on screen (or about to be). */
	public static boolean showing() {
		return shown != null;
	}
}
