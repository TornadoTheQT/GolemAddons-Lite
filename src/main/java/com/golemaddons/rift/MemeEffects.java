package com.golemaddons.rift;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.config.GolemConfig;
import com.golemaddons.theme.Palette;
import com.golemaddons.theme.Themes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Util;

/**
 * Meme Mode's sounds and visuals. Sounds: each trigger's {@code golemaddons:meme.<trigger>} sound, the most specific
 * one that's defined, once per kill. Visuals: a registered {@link MemeVisual} for the most specific trigger, else the
 * default splash: the mob's name popping in over what it dropped, with confetti in the theme's and drops' colours.
 */
public final class MemeEffects {
	private static final long SPLASH_MS = 2600;
	private static final int CONFETTI = 46;
	private static final Map<String, MemeVisual> VISUALS = new HashMap<>();
	private static final Map<String, SoundEvent> SOUNDS = new HashMap<>();

	private static RiftKill showing;
	/** The splash shows a spawn ("has spawned!") rather than a kill's drops. */
	private static boolean showingSpawn;
	private static MemeVisual showingVisual;
	private static long shownAt;

	private MemeEffects() {
	}

	/** A custom visual for a trigger (replaces the default splash for kills that set it off). */
	public static void visual(MemeTrigger trigger, MemeVisual visual) {
		VISUALS.put(trigger.id(), visual);
	}

	/** A sound for a trigger, overriding the {@code golemaddons:meme.<trigger>} lookup. */
	public static void sound(MemeTrigger trigger, SoundEvent sound) {
		SOUNDS.put(trigger.id(), sound);
	}

	/** Shows and plays a kill's effects (no hooks: those fire from {@link MemeMode}); also the settings page's preview. */
	public static void play(RiftKill kill, GolemConfig.MemeMode settings) {
		start(MemeTrigger.of(kill), kill, false, settings);
	}

	/** Shows and plays a spawn's effects: its trigger's sound or pack category, and the "has spawned!" splash. */
	public static void playSpawn(RiftMob mob, GolemConfig.MemeMode settings) {
		start(List.of(MemeTrigger.spawn(mob)), new RiftKill(mob, java.util.Map.of(), Util.getMillis()), true, settings);
	}

	private static void start(List<MemeTrigger> triggers, RiftKill kill, boolean spawn, GolemConfig.MemeMode settings) {
		// The meme pack first: its sound and a GIF for the outcome's category; a sound set by trigger otherwise.
		String category = settings.pack ? settings.categoryFor(triggers.stream().map(MemeTrigger::id).toList()) : null;
		float volume = settings.sounds ? settings.volume / 100f : 0f;
		boolean packPlayed = category != null && com.golemaddons.memes.MemePlayer.play(category, volume, settings.visuals);
		if (!packPlayed && volume > 0) sound(triggers, volume);
		if (settings.visuals) {
			showing = kill;
			showingSpawn = spawn;
			shownAt = Util.getMillis();
			showingVisual = null;
			for (MemeTrigger t : triggers) {
				MemeVisual v = VISUALS.get(t.id());
				if (v != null) {
					showingVisual = v;
					break;
				}
			}
		}
	}

	private static void sound(List<MemeTrigger> triggers, float volume) {
		Minecraft mc = Minecraft.getInstance();
		for (MemeTrigger t : triggers) {
			SoundEvent event = SOUNDS.get(t.id());
			if (event == null) {
				Identifier id = Identifier.fromNamespaceAndPath(GolemAddonsClient.MOD_ID, t.soundPath());
				// Only sounds something defines: an undefined one would log a warning on every kill.
				if (mc.getSoundManager().getSoundEvent(id) == null) continue;
				event = SoundEvent.createVariableRangeEvent(id);
			}
			mc.getSoundManager().play(SimpleSoundInstance.forUI(event, 1f, volume));
			return;
		}
	}

	/** Drawn from the HUD layer every frame: the splash, then a meme pack GIF under it. */
	static void draw(GuiGraphicsExtractor g) {
		drawSplash(g);
		if (com.golemaddons.memes.MemePlayer.showing()) {
			int h = g.guiHeight();
			com.golemaddons.memes.MemePlayer.draw(g, SafeZones.gifTop(h), SafeZones.gifBottom(h) - SafeZones.gifTop(h));
		}
	}

	/** A kill worth the big splash: it dropped something better than Goop. */
	private static boolean big(RiftKill kill) {
		List<RiftDrop> drops = MemeTrigger.byRarity(kill);
		return !drops.isEmpty() && drops.getFirst() != RiftDrop.GOOP;
	}

	/**
	 * Where the splash's parts go, from its final title size (so nothing shifts while the title pops in): the band, the
	 * title in it with room above, the drop rows under the title, and the accent line along the band's bottom edge.
	 */
	record SplashLayout(int top, float titleCenter, float titleScale, int rowsTop, int bottom, int rows) {
		static final int PAD = 6;
		static final int ROW = 10;

		/**
		 * Ends just above the band where the server's own titles are drawn. On a screen too short for everything, the
		 * title shrinks first, then only as many drop rows as fit are shown (rarest first).
		 */
		static SplashLayout of(int screenHeight, boolean big, int dropRows) {
			int room = SafeZones.splashBottom(screenHeight) - 2;
			float titleScale = big ? 2.6f : 2f;
			int wanted = Math.max(1, dropRows);
			if (height(titleScale, wanted) > room) titleScale = 2f;
			int rows = wanted;
			while (rows > 1 && height(titleScale, rows) > room) rows--;
			int top = Math.max(2, SafeZones.splashBottom(screenHeight) - height(titleScale, rows));
			float titleTop = top + PAD;
			float titleCenter = titleTop + 4.5f * titleScale;
			int rowsTop = Math.round(titleTop + 9 * titleScale) + 5;
			int bottom = rowsTop + rows * ROW + PAD - 2;
			return new SplashLayout(top, titleCenter, titleScale, rowsTop, bottom, rows);
		}

		private static int height(float titleScale, int rows) {
			return PAD + Math.round(9 * titleScale) + 5 + rows * ROW + PAD - 2;
		}
	}

	private static void drawSplash(GuiGraphicsExtractor g) {
		RiftKill kill = showing;
		if (kill == null) return;
		float s = (Util.getMillis() - shownAt) / 1000f;
		int w = g.guiWidth(), h = g.guiHeight();
		if (showingVisual != null) {
			boolean more;
			try {
				more = showingVisual.draw(g, kill, s, w, h);
			} catch (RuntimeException e) {
				com.golemaddons.util.Diag.failed("Meme Mode visual", e);
				more = false;
			}
			if (!more) showing = null;
			return;
		}
		if (s * 1000 > SPLASH_MS) {
			showing = null;
			return;
		}
		splash(g, kill, s, w, h);
	}

	private static void splash(GuiGraphicsExtractor g, RiftKill kill, float s, int w, int h) {
		Font font = Minecraft.getInstance().font;
		Palette p = Themes.current();
		List<RiftDrop> drops = MemeTrigger.byRarity(kill);
		boolean spawn = showingSpawn;
		boolean big = spawn || !drops.isEmpty() && drops.getFirst() != RiftDrop.GOOP;
		float fadeOut = Math.clamp((SPLASH_MS / 1000f - s) / 0.4f, 0f, 1f);
		float in = Math.clamp(s / 0.35f, 0f, 1f);
		// Ease out with a little overshoot, so the title pops.
		float pop = 1f + 2.4f * (float) Math.pow(in - 1, 3) + 1.4f * (float) Math.pow(in - 1, 2);
		float alpha = Math.min(in * 2f, 1f) * fadeOut;
		int cx = w / 2;
		int cy = Math.round(SplashLayout.of(h, big, drops.size()).titleCenter());
		int accent = spawn ? p.accent2() : drops.isEmpty() ? p.accent() : 0xFF000000 | drops.getFirst().color;

		// Confetti: fixed seeds, so it costs no allocation and looks the same each frame.
		if (big || drops.size() > 1) {
			int n = big ? CONFETTI : CONFETTI / 2;
			for (int i = 0; i < n; i++) {
				float seed = i * 12.9898f;
				float rx = frac((float) Math.sin(seed) * 43758.55f) * 2f - 1f;
				float speed = 60f + 90f * frac((float) Math.sin(seed * 1.7f) * 24634.63f);
				float px = cx + rx * (70f + 110f * s) + (float) Math.sin(s * 6f + i) * 4f;
				float py = cy - 10f - speed * s + 120f * s * s;
				int color = switch (i % 3) {
					case 0 -> accent;
					case 1 -> p.accent();
					default -> p.accent2();
				};
				int size = 1 + (i % 3 == 0 ? 1 : 0);
				g.fill(Math.round(px), Math.round(py), Math.round(px) + size + 1, Math.round(py) + size, Palette.alpha(color, alpha));
			}
		}

		MutableComponent title = Component.literal(kill.mob().displayName.toUpperCase(java.util.Locale.ROOT)).withStyle(st -> st.withBold(true));
		SplashLayout layout = SplashLayout.of(h, big, drops.size());
		float scale = layout.titleScale() * Math.max(0.2f, pop);
		int tw = font.width(title);
		// A soft band behind the text keeps it readable over a bright sky; the accent line runs along its bottom edge.
		int bandW = Math.round(Math.max(tw * layout.titleScale(), 140) / 2f) + 18;
		g.fillGradient(cx - bandW, layout.top(), cx + bandW, layout.bottom(),
				Palette.alpha(p.hudBg(), 0.2f * alpha), Palette.alpha(p.hudBg(), 0.75f * alpha));
		g.fill(cx - bandW, layout.bottom() - 1, cx + bandW, layout.bottom(), Palette.alpha(accent, alpha));
		// Scaled about its own middle, so the pop never pushes it into the band's edge.
		g.pose().pushMatrix();
		g.pose().translate(cx, layout.titleCenter());
		g.pose().scale(scale, scale);
		g.text(font, title, -tw / 2, -4, Palette.alpha(accent, alpha), true);
		g.pose().popMatrix();

		int ly = layout.rowsTop();
		if (spawn) {
			float rowIn = Math.clamp((s - 0.2f) / 0.25f, 0f, 1f);
			g.centeredText(font, Component.translatable("golemaddons.meme.spawned"), cx, ly + Math.round((1f - rowIn) * 4f),
					Palette.alpha(p.text(), alpha * rowIn));
			return;
		}
		if (drops.isEmpty()) {
			Component none = Component.translatable("golemaddons.meme.nothing");
			g.centeredText(font, none, cx, ly, Palette.alpha(p.muted(), alpha));
			return;
		}
		for (int i = 0; i < Math.min(drops.size(), layout.rows()); i++) {
			RiftDrop d = drops.get(i);
			float rowIn = Math.clamp((s - 0.25f - i * 0.12f) / 0.25f, 0f, 1f);
			if (rowIn <= 0f) continue;
			Component row = Component.literal(kill.count(d) + "× ").withColor(p.text() & 0xFFFFFF)
					.append(Component.literal(d.displayName).withColor(d.color));
			int slide = Math.round((1f - rowIn) * 4f);
			g.centeredText(font, row, cx, ly + i * 10 + slide, Palette.alpha(0xFFFFFFFF, alpha * rowIn));
		}
	}

	private static float frac(float v) {
		return v - (float) Math.floor(v);
	}
}
