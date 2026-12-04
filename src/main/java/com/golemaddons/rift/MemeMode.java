package com.golemaddons.rift;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.config.ConfigManager;
import com.golemaddons.config.GolemConfig;
import com.golemaddons.render.RiftHaze;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Meme Mode: notices your Special Zealots and Goops spawning and dying, and what each dropped, then fires
 * {@link MemeHooks} and plays {@link MemeEffects}.
 *
 * <p><b>Spawns</b> come from the server's personal title ("A Special Zealot has spawned nearby!") and, with /debug
 * on, your spawn roll that hit ({@link RiftSignals}). <b>Kills</b> are deaths of mobs you hurt, whatever you hurt them
 * with: the server's damage events name you as the cause (a scythe bolt, a sword, an arrow), a melee hit counts, and a
 * scythe cast credits the deaths along its bolt for a moment ({@link Strikes}). A Special Zealot is known by its name.
 * In the Rift every mob is renamed, so a Goop is the slime you kill there, or the next mob you kill after your Goop
 * spawned. <b>Drops</b> are the server's drop lines and kill results, and what lands in your inventory just after
 * (Goop isn't announced), grouped per kill by {@link RiftKillTracker}.
 */
public final class MemeMode {
	/** A hit this long ago still makes a death yours. */
	private static final long HIT_MS = 6_000;
	/** A spawn of yours arms the next kill for this long (in the Rift, where names can't say which mob it is). */
	private static final long ARMED_MS = 60_000;
	/** A death this far away is not seen as one (mobs unload far off without dying). */
	private static final double DEATH_RANGE = 32;
	/** Signals of one spawn (title, subtitle, roll) arrive together. */
	private static final long SPAWN_DEDUPE_MS = 3_000;
	private static final String COOLDOWN = "This ability is on cooldown";
	/** A Giant's Sword cast: it lands where you were aiming. */
	private static final String SWORD_CAST = "You hear something falling from the sky";

	private static volatile GolemConfig.MemeMode settings = new GolemConfig.MemeMode();
	/** When you last hurt each entity (by id), from damage events and melee hits. */
	private static final Map<Integer, Long> hurt = new HashMap<>();
	/** Deaths already counted, so the death animation and the removal after it are one kill. */
	private static final Set<Integer> counted = new LinkedHashSet<>();
	private static final Strikes strikes = new Strikes();
	private static final RiftKillTracker tracker = new RiftKillTracker(MemeMode::killed);
	private static final Map<RiftMob, Long> spawnedAt = new EnumMap<>(RiftMob.class);
	/** What you carried of each drop last time, by ordinal, and this count (reused: no allocation per tick). */
	private static final int[] held = new int[RiftDrop.values().length];
	private static final int[] counting = new int[RiftDrop.values().length];
	private static final RiftDrop[] DROPS = RiftDrop.values();
	private static boolean heldKnown;
	private static int countedAt = -1;

	private MemeMode() {
	}

	public static void register(ConfigManager config) {
		config.addListener(c -> settings = c.memeMode.copy());
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && settings.enabled) hurt.put(entity.getId(), Util.getMillis());
			return InteractionResult.PASS;
		});
		UseItemCallback.EVENT.register((player, level, hand) -> {
			// Main hand only: vanilla tries the off hand too when the main hand passes.
			if (level.isClientSide() && settings.enabled && hand == InteractionHand.MAIN_HAND) {
				ItemStack held = player.getMainHandItem();
				boolean roses = roses(held);
				if (scythe(held) || roses) {
					Vec3 eye = player.getEyePosition();
					Vec3 end = player.pick(30, 1f, false).getLocation();
					double[] from = {eye.x, eye.y, eye.z}, to = {end.x, end.y, end.z};
					if (roses) strikes.roses(from, to, Util.getMillis());
					else strikes.bolt(from, to, Util.getMillis());
				}
			}
			return InteractionResult.PASS;
		});
		ClientReceiveMessageEvents.GAME.register(MemeMode::chat);
		ClientReceiveMessageEvents.GAME_CANCELED.register(MemeMode::chat);
		ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (settings.enabled) unloaded(entity);
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			long start = System.nanoTime();
			tick(mc);
			com.golemaddons.util.Diag.timed("Meme Mode tick", start);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> reset());
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(GolemAddonsClient.MOD_ID, "meme_splash"), (g, delta) -> {
			if (!Minecraft.getInstance().options.hideGui) MemeEffects.draw(g);
		});
	}

	/** A Frozen or Glacial Scythe, or anything else named a scythe: its right-click fires a bolt. */
	public static boolean scythe(ItemStack stack) {
		return !stack.isEmpty() && stack.getHoverName().getString().contains("Scythe");
	}

	/** The Flower of Truth or the Bouquet of Lies: a right-click throws homing roses. */
	private static boolean roses(ItemStack stack) {
		if (stack.isEmpty()) return false;
		String name = stack.getHoverName().getString();
		return name.contains("Flower of Truth") || name.contains("Bouquet of Lies");
	}

	private static boolean wanted(RiftMob mob) {
		return mob == RiftMob.SPECIAL_ZEALOT ? settings.zealot : settings.goop;
	}

	private static void reset() {
		hurt.clear();
		counted.clear();
		strikes.clear();
		tracker.clear();
		spawnedAt.clear();
		java.util.Arrays.fill(held, 0);
		heldKnown = false;
		countedAt = -1;
	}

	// ---- signals ---------------------------------------------------------------------------------------------

	/** The server's damage event: who was hurt, and who caused it (you, for your bolts as well as your swings). */
	public static void onDamage(int entityId, int causeId, int directId) {
		Minecraft mc = Minecraft.getInstance();
		if (!settings.enabled || mc.player == null) return;
		int me = mc.player.getId();
		if (causeId == me || directId == me) hurt.put(entityId, Util.getMillis());
	}

	/** A title or subtitle the server showed you. */
	public static void onTitle(Component text) {
		if (!settings.enabled || text == null) return;
		RiftMob mob = RiftSignals.spawnTitle(com.golemaddons.boss.Sidebar.clean(text.getString()));
		if (mob != null) spawned(mob);
	}

	private static void chat(Component message, boolean overlay) {
		if (overlay || !settings.enabled) return;
		long now = Util.getMillis();
		for (String raw : message.getString().split("\\R")) {
			String line = com.golemaddons.boss.Sidebar.clean(raw);
			if (line.startsWith(COOLDOWN)) {
				strikes.refused(now);
				continue;
			}
			if (line.contains(SWORD_CAST)) {
				Minecraft mc = Minecraft.getInstance();
				if (mc.player != null) {
					Vec3 at = mc.player.pick(30, 1f, false).getLocation();
					strikes.sword(new double[] {at.x, at.y, at.z}, now);
				}
				continue;
			}
			RiftMob rolled = RiftSignals.spawnRoll(line);
			if (rolled != null) {
				spawned(rolled);
				continue;
			}
			RiftSignals.Result result = RiftSignals.result(line);
			if (result != null) {
				if (wanted(result.mob())) for (RiftSignals.Drop d : result.drops()) tracker.result(result.mob(), d.item(), d.count(), now);
				continue;
			}
			DropLine.Drop d = DropLine.parse(line);
			if (d != null && wanted(d.item().mob)) tracker.chat(d.item(), d.count(), now);
		}
	}

	private static void spawned(RiftMob mob) {
		long now = Util.getMillis();
		Long last = spawnedAt.get(mob);
		spawnedAt.put(mob, now);
		if (last != null && now - last < SPAWN_DEDUPE_MS) return; // the same spawn's other signals
		GolemConfig.MemeMode s = settings;
		if (!wanted(mob) || !s.spawns) return;
		MemeHooks.spawned(mob);
		MemeEffects.playSpawn(mob, s);
	}

	// ---- deaths ----------------------------------------------------------------------------------------------

	private static void tick(Minecraft mc) {
		if (!settings.enabled || mc.level == null || mc.player == null) {
			if (!hurt.isEmpty() || heldKnown) reset();
			return;
		}
		long now = Util.getMillis();
		// Mobs you hurt that are dying now.
		for (Iterator<Map.Entry<Integer, Long>> it = hurt.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Integer, Long> e = it.next();
			Entity entity = mc.level.getEntity(e.getKey());
			if (entity instanceof LivingEntity le && le.isDeadOrDying()) {
				died(entity, true, now);
				it.remove();
			} else if (entity == null || now - e.getValue() > HIT_MS) {
				it.remove();
			}
		}
		// Deaths inside a scythe bolt's path, of mobs the server never said you hit.
		if (strikesLive(now)) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof LivingEntity le && le.isDeadOrDying() && !(e instanceof Player) && !counted.contains(e.getId())
						&& strikes.explains(e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), now)) {
					died(e, true, now);
				}
			}
		}
		strikes.expire(now);
		inventory(mc.player.getInventory(), now);
		tracker.flush(now);
	}

	private static boolean strikesLive(long now) {
		return strikes.any(now);
	}

	/** A mob was removed: one you hurt a moment ago that vanished near you died (some are removed without a death). */
	private static void unloaded(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || e instanceof Player || counted.contains(e.getId())) return;
		Long at = hurt.remove(e.getId());
		long now = Util.getMillis();
		boolean mine = at != null && now - at <= HIT_MS || strikes.explains(e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), now);
		if (mine && e.position().distanceTo(mc.player.position()) <= DEATH_RANGE) died(e, true, now);
	}

	/** A death of yours: a kill to report when it's a Special Zealot or a Goop. */
	private static void died(Entity e, boolean mine, long now) {
		if (!mine || !counted.add(e.getId())) return;
		while (counted.size() > 512) {
			Iterator<Integer> old = counted.iterator();
			old.next();
			old.remove();
		}
		RiftMob mob = mobOf(e, now);
		if (mob != null && wanted(mob)) {
			tracker.killed(mob, now);
			if (mob == RiftMob.GOOP) spawnedAt.remove(RiftMob.GOOP); // the armed spawn is spent
		}
	}

	/**
	 * Which of the two mobs a dead entity was. A Special Zealot says so in its name. In the Rift names are masked, so a
	 * Goop is a slime there, or any mob you kill while your Goop spawn is still fresh.
	 */
	static RiftMob mobOf(Entity e, long now) {
		RiftMob named = RiftMob.ofName(e.getCustomName() == null ? "" : com.golemaddons.boss.Sidebar.clean(e.getCustomName().getString()));
		if (named != null) return named;
		if (!RiftHaze.inRift()) return null;
		if (e instanceof Slime) return RiftMob.GOOP;
		Long goop = spawnedAt.get(RiftMob.GOOP);
		return goop != null && now - goop <= ARMED_MS ? RiftMob.GOOP : null;
	}

	// ---- drops -----------------------------------------------------------------------------------------------

	/** Counts the drops you carry and reports any that just appeared. Only when the inventory changed. */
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
}
