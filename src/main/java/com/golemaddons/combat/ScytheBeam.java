package com.golemaddons.combat;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.config.ConfigManager;
import com.golemaddons.config.GolemConfig;
import com.golemaddons.rift.MemeMode;
import com.golemaddons.theme.Themes;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

/**
 * Glacial Scythe: hides its ice bolt's particles and draws one clean line where the bolt flew. Your own bolt is drawn
 * from your aim the moment you cast it; other players' bolts are traced from the particles that were hidden
 * ({@link BeamLine}). Which particles count is a list in the settings; {@code /gascythe listen} names the ones
 * spawning near you for a few seconds, each with a button to add it.
 */
public final class ScytheBeam {
	/** How far a cast's line reaches when your aim hits nothing. */
	private static final double RANGE = 30;
	private static final long LISTEN_MS = 5_000;
	private static final double NEAR = 16;
	/** After your own cast, its particles are yours: no second (traced) line for them. */
	private static final long OWN_MS = 300;

	private static volatile GolemConfig.Scythe settings = new GolemConfig.Scythe();
	private static volatile Set<ParticleType<?>> hidden = Set.of();
	/** This tick's hidden particles, for tracing other players' bolts. */
	private static final List<double[]> points = new ArrayList<>();
	private static final List<Vec3[]> ownLines = new ArrayList<>();
	private static long ownAt;
	private static long listenUntil;
	/** Lines drawn so far (for the in-game test: a line the game refused would otherwise fail silently). */
	private static int drawn;
	private static final Set<String> named = new HashSet<>();

	private ScytheBeam() {
	}

	public static void register(ConfigManager config) {
		config.addListener(c -> {
			settings = c.scythe.copy();
			Set<ParticleType<?>> types = new HashSet<>();
			for (String id : BeamLine.ids(c.scythe.particles)) {
				Identifier key = Identifier.tryParse(id);
				if (key != null) BuiltInRegistries.PARTICLE_TYPE.getOptional(key).ifPresent(types::add);
			}
			hidden = Set.copyOf(types);
		});
		UseItemCallback.EVENT.register((player, level, hand) -> {
			GolemConfig.Scythe s = settings;
			if (level.isClientSide() && s.enabled && s.line && hand == InteractionHand.MAIN_HAND && MemeMode.scythe(player.getMainHandItem())) {
				Vec3 look = player.getViewVector(1f);
				// From in front of the hand, not the eye, so the line isn't a dot in the middle of your screen.
				Vec3 from = player.getEyePosition().add(look.scale(0.8)).add(0, -0.2, 0);
				Vec3 to = player.pick(RANGE, 1f, false).getLocation();
				ownLines.add(new Vec3[] {from, to});
				ownAt = Util.getMillis();
			}
			return InteractionResult.PASS;
		});
		ClientTickEvents.END_CLIENT_TICK.register(ScytheBeam::tick);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(literal("gascythe")
				.then(literal("listen").executes(c -> {
					listen();
					return 1;
				}))
				.then(literal("add").then(argument("id", StringArgumentType.greedyString()).executes(c -> {
					add(StringArgumentType.getString(c, "id"));
					return 1;
				})))));
	}

	/** Called for every particle about to be made (render thread). True to drop it. */
	public static boolean hides(ParticleOptions particle, double x, double y, double z) {
		if (listenUntil != 0) heard(particle, x, y, z);
		GolemConfig.Scythe s = settings;
		if (!s.enabled || !s.hideParticles || !hidden.contains(particle.getType())) return false;
		if (s.line && s.othersLines && points.size() < BeamLine.MAX_POINTS) points.add(new double[] {x, y, z});
		return true;
	}

	private static void tick(Minecraft mc) {
		GolemConfig.Scythe s = settings;
		if (mc.level == null || mc.player == null || !s.enabled || !s.line) {
			points.clear();
			ownLines.clear();
			return;
		}
		for (Vec3[] l : ownLines) draw(l[0], l[1], s);
		ownLines.clear();
		if (points.isEmpty()) return;
		double[][] ends = Util.getMillis() - ownAt <= OWN_MS ? null : BeamLine.ends(points);
		points.clear();
		if (ends == null) return;
		Vec3 a = new Vec3(ends[0][0], ends[0][1], ends[0][2]);
		if (a.distanceTo(mc.player.position()) > 64) return;
		draw(a, new Vec3(ends[1][0], ends[1][1], ends[1][2]), s);
	}

	private static void draw(Vec3 from, Vec3 to, GolemConfig.Scythe s) {
		try {
			// Ticks run with the game's gizmo collector open, so the line is kept for its time and drawn every frame.
			GizmoProperties g = Gizmos.line(from, to, s.lineColor, s.lineWidth).persistForMillis(s.lineMs);
			if (s.fade) g.fadeOut();
			if (s.throughWalls) g.setAlwaysOnTop();
			drawn++;
		} catch (IllegalStateException e) {
			// no collector open this tick: skip this line
		}
	}

	// ---- finding the particle ids --------------------------------------------------------------------------

	private static void listen() {
		named.clear();
		listenUntil = Util.getMillis() + LISTEN_MS;
		say(Component.translatable("golemaddons.scythe.listening"));
	}

	private static void heard(ParticleOptions particle, double x, double y, double z) {
		if (Util.getMillis() > listenUntil) {
			listenUntil = 0;
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		Identifier key = BuiltInRegistries.PARTICLE_TYPE.getKey(particle.getType());
		if (key == null || mc.player == null || mc.player.distanceToSqr(x, y, z) > NEAR * NEAR || !named.add(key.toString())) return;
		String id = key.getNamespace().equals("minecraft") ? key.getPath() : key.toString();
		boolean listed = BeamLine.ids(settings.particles).contains(key.toString());
		Component line = Component.literal(id).withColor(Themes.current().accent2() & 0xFFFFFF);
		if (listed) {
			line = Component.empty().append(line).append(Component.translatable("golemaddons.scythe.listed").withColor(Themes.current().muted() & 0xFFFFFF));
		} else {
			line = Component.empty().append(line).append(Component.literal("  "))
					.append(Component.translatable("golemaddons.scythe.add").withStyle(st -> st.withColor(Themes.current().good() & 0xFFFFFF)
							.withClickEvent(new ClickEvent.RunCommand("/gascythe add " + id))
							.withHoverEvent(new HoverEvent.ShowText(Component.translatable("golemaddons.scythe.add.tooltip", id)))));
		}
		Component out = line;
		mc.execute(() -> say(out));
	}

	private static void add(String id) {
		GolemConfig next = GolemAddonsClient.config().get().copy();
		Set<String> ids = new LinkedHashSet<>(BeamLine.ids(next.scythe.particles));
		String full = id.strip().contains(":") ? id.strip() : "minecraft:" + id.strip();
		if (ids.add(full.toLowerCase(java.util.Locale.ROOT))) {
			List<String> shown = new ArrayList<>();
			for (String i : ids) shown.add(i.startsWith("minecraft:") ? i.substring(10) : i);
			next.scythe.particles = String.join(", ", shown);
			GolemAddonsClient.config().save(next);
		}
		say(Component.translatable("golemaddons.scythe.added", id.strip()));
	}

	private static void say(Component text) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		var p = Themes.current();
		mc.player.sendSystemMessage(Component.empty().append(Component.literal("GA").withColor(p.accent() & 0xFFFFFF))
				.append(Component.literal(" » ").withColor(p.faint() & 0xFFFFFF)).append(text));
	}

	public static int linesDrawn() {
		return drawn;
	}

	/** A cast of yours from {@code from} to {@code to}, drawn at the end of this tick (as a right-click does). */
	public static void cast(Vec3 from, Vec3 to) {
		ownLines.add(new Vec3[] {from, to});
		ownAt = Util.getMillis();
	}

	/** Starts listening from the settings page (which closes so you can cast). */
	public static void startListening() {
		listen();
	}
}
