package com.golemaddons.rift;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.config.ConfigManager;
import com.golemaddons.config.GolemConfig;
import com.golemaddons.render.RiftHaze;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * Meme Mode: notices when you kill a Special Zealot or a Goop in the Rift and what it dropped, then fires
 * {@link MemeHooks} and plays {@link MemeEffects}.
 *
 * <p>A kill: a mob you hit (named by its own name or the name tag floating over it) dies within a few seconds.
 * Drops: the server's drop lines, and what lands in your inventory just after, merged by {@link RiftKillTracker}.
 * Does nothing outside the Rift or while switched off.
 */
public final class MemeMode {
	/** A hit this long ago still makes the death yours. */
	private static final long HIT_MS = 6_000;
	/** A mob you hit that vanishes this soon after is taken as killed (servers may remove the body at once). */
	private static final long VANISH_MS = 1_500;

	private record Hit(RiftMob mob, long at) {
	}

	private static volatile GolemConfig.MemeMode settings = new GolemConfig.MemeMode();
	private static final Map<Integer, Hit> hits = new HashMap<>();
	private static final RiftKillTracker tracker = new RiftKillTracker(MemeMode::killed);
	/** What you carried of each drop last tick, by ordinal, and this tick's count (reused: no allocation per tick). */
	private static final int[] held = new int[RiftDrop.values().length];
	private static final int[] counting = new int[RiftDrop.values().length];
	private static final RiftDrop[] DROPS = RiftDrop.values();
	private static boolean heldKnown;
	/** The inventory's change counter when last counted: unchanged means nothing to count. */
	private static int countedAt = -1;

	private MemeMode() {
	}

	public static void register(ConfigManager config) {
		config.addListener(c -> settings = c.memeMode.copy());
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && live()) {
				RiftMob mob = mobOf(entity);
				if (mob != null && wanted(mob)) hits.put(entity.getId(), new Hit(mob, Util.getMillis()));
			}
			return InteractionResult.PASS;
		});
		ClientReceiveMessageEvents.GAME.register((m, overlay) -> chat(m, overlay));
		ClientReceiveMessageEvents.GAME_CANCELED.register((m, overlay) -> chat(m, overlay));
		ClientTickEvents.END_CLIENT_TICK.register(MemeMode::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> reset());
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(GolemAddonsClient.MOD_ID, "meme_splash"), (g, delta) -> {
			if (!Minecraft.getInstance().options.hideGui) MemeEffects.draw(g);
		});
	}

	/** On and in the Rift. */
	private static boolean live() {
		return settings.enabled && RiftHaze.inRift();
	}

	private static boolean wanted(RiftMob mob) {
		return mob == RiftMob.SPECIAL_ZEALOT ? settings.zealot : settings.goop;
	}

	private static void reset() {
		hits.clear();
		tracker.clear();
		java.util.Arrays.fill(held, 0);
		heldKnown = false;
		countedAt = -1;
	}

	private static void chat(Component message, boolean overlay) {
		if (overlay || !live()) return;
		for (String line : message.getString().split("\\R")) {
			DropLine.Drop d = DropLine.parse(com.golemaddons.boss.Sidebar.clean(line));
			if (d != null && wanted(d.item().mob)) tracker.chat(d.item(), d.count(), Util.getMillis());
		}
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || !live()) {
			if (!hits.isEmpty() || heldKnown) reset();
			return;
		}
		long now = Util.getMillis();
		for (Iterator<Map.Entry<Integer, Hit>> it = hits.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Integer, Hit> e = it.next();
			Hit hit = e.getValue();
			Entity entity = mc.level.getEntity(e.getKey());
			boolean dead = entity == null ? now - hit.at < VANISH_MS
					: entity instanceof LivingEntity le && (le.isDeadOrDying() || le.getHealth() <= 0f);
			if (dead) {
				tracker.killed(hit.mob, now);
				it.remove();
			} else if (entity == null || now - hit.at > HIT_MS) {
				it.remove();
			}
		}
		inventory(mc.player.getInventory(), now);
		tracker.flush(now);
	}

	/** Counts the Rift drops you carry and reports any that just appeared. */
	private static void inventory(Inventory inv, long now) {
		if (inv.getTimesChanged() == countedAt) return;
		countedAt = inv.getTimesChanged();
		java.util.Arrays.fill(counting, 0);
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty()) continue;
			RiftDrop d = RiftDrop.of(com.golemaddons.boss.Sidebar.clean(s.getHoverName().getString()));
			if (d != null) counting[d.ordinal()] += s.getCount();
		}
		for (int i = 0; i < DROPS.length; i++) {
			int gained = counting[i] - held[i];
			if (heldKnown && gained > 0 && wanted(DROPS[i].mob)) tracker.inventory(DROPS[i], gained, now);
			held[i] = counting[i];
		}
		heldKnown = true;
	}

	private static void killed(RiftKill kill) {
		GolemConfig.MemeMode s = settings;
		if (!s.enabled || !wanted(kill.mob())) return;
		MemeHooks.fire(kill);
		MemeEffects.play(kill, s);
	}

	/** The Rift mob an entity is: by its own name, or by a name tag floating just above it. */
	static RiftMob mobOf(Entity e) {
		if (e instanceof Player) return null;
		RiftMob own = RiftMob.ofName(name(e));
		if (own != null) return own;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return null;
		AABB above = e.getBoundingBox().inflate(0.6, 0, 0.6).expandTowards(0, 2.5, 0);
		for (Entity tag : mc.level.getEntities(e, above)) {
			if (tag instanceof Player) continue;
			RiftMob m = RiftMob.ofName(name(tag));
			if (m != null) return m;
		}
		return null;
	}

	private static String name(Entity e) {
		if (e instanceof Display.TextDisplay td) return com.golemaddons.boss.Sidebar.clean(td.getText().getString());
		Component c = e.getCustomName();
		return c == null ? "" : com.golemaddons.boss.Sidebar.clean(c.getString());
	}
}
