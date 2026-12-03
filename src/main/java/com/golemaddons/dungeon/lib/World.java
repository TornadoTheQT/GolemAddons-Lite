package com.golemaddons.dungeon.lib;

import com.golemaddons.GolemAddonsClient;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * In-world drawing through the game's gizmos, with real depth. Features register a painter once; painters run every
 * client tick while you're in a world, and what they add is drawn for every frame of that tick.
 */
public final class World {
	private static final List<Runnable> PAINTERS = new ArrayList<>();
	private static boolean ready;

	private World() {
	}

	public static void init() {
		if (ready) return;
		ready = true;
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.player == null || !Area.inDungeon() || !GolemAddonsClient.config().get().dungeons.enabled) return;
			for (Runnable p : PAINTERS) {
				try {
					p.run();
				} catch (RuntimeException e) {
					GolemAddonsClient.LOGGER.error("Dungeon painter failed", e);
				}
			}
		});
	}

	public static void paint(Runnable painter) {
		PAINTERS.add(painter);
	}

	public static int fillOf(int argb) {
		return (argb & 0x00FFFFFF) | 0x40000000;
	}

	public static void box(AABB box, int argb, boolean outline, boolean fill, boolean throughWalls) {
		GizmoStyle style = outline && fill ? GizmoStyle.strokeAndFill(argb, 2f, fillOf(argb))
				: fill ? GizmoStyle.fill(fillOf(argb)) : GizmoStyle.stroke(argb, 2f);
		var g = Gizmos.cuboid(box, style);
		if (throughWalls) g.setAlwaysOnTop();
	}

	public static void block(BlockPos pos, int argb, boolean fill, boolean throughWalls) {
		box(new AABB(pos), argb, true, fill, throughWalls);
	}

	public static void line(Vec3 from, Vec3 to, int argb, float width, boolean throughWalls) {
		var g = Gizmos.line(from, to, argb, width);
		if (throughWalls) g.setAlwaysOnTop();
	}

	/** A flat band lying level between two places, this many blocks wide, so it shows even running away from you. */
	public static void ribbon(Vec3 from, Vec3 to, int argb, double width, boolean throughWalls) {
		double dx = to.x - from.x, dz = to.z - from.z, flat = Math.sqrt(dx * dx + dz * dz);
		Vec3 side = flat < 1e-6 ? new Vec3(width / 2, 0, 0) : new Vec3(-dz / flat * width / 2, 0, dx / flat * width / 2);
		GizmoStyle style = GizmoStyle.fill((argb & 0x00FFFFFF) | 0xB0000000);
		var up = Gizmos.rect(from.subtract(side), from.add(side), to.add(side), to.subtract(side), style);
		var down = Gizmos.rect(to.subtract(side), to.add(side), from.add(side), from.subtract(side), style);
		if (throughWalls) {
			up.setAlwaysOnTop();
			down.setAlwaysOnTop();
		}
		line(from, to, argb, 3f, throughWalls);
	}

	/** Text floating at a spot, facing you, seen through walls. */
	public static void text(Vec3 at, String text, int argb) {
		Gizmos.billboardText(text, at, TextGizmo.Style.forColorAndCentered(argb).withScale(0.6f)).setAlwaysOnTop();
	}
}
