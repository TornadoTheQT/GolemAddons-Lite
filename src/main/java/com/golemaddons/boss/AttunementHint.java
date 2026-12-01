package com.golemaddons.boss;

import com.golemaddons.config.GolemConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.AABB;

/**
 * Riftborn Seraph attunement hint. While you aim at something with a mark (VOID, FLESH, ICHOR, AETHER) on its name
 * tag, or the action bar says which attunement to use, a line under the crosshair says which dagger and attunement
 * are needed and whether yours already matches.
 */
final class AttunementHint implements BossFeature {
	static final long HINT_VALID_MS = 1500;

	/** The last action bar instruction and when it was seen. */
	private Attunement actionBar;
	private long actionBarAt;
	/** What to show this frame; null for nothing. */
	private volatile Line line;

	record Line(Component text, int color) {
	}

	@Override
	public BossType boss() {
		return BossType.RIFTBORN_SERAPH;
	}

	@Override
	public void onActionBar(String text, GolemConfig config) {
		Attunement a = Attunement.fromHint(text);
		if (a != null) {
			actionBar = a;
			actionBarAt = Util.getMillis();
		}
	}

	@Override
	public void onTick(Minecraft mc, GolemConfig config) {
		GolemConfig.Riftborn r = config.riftborn;
		if (!r.attunementHint || mc.player == null) {
			line = null;
			return;
		}
		Attunement need = targetMark(mc);
		if (need == null && r.actionBarHint && actionBar != null && Util.getMillis() - actionBarAt < HINT_VALID_MS) need = actionBar;
		line = need == null ? null : describe(mc, need);
	}

	private static Line describe(Minecraft mc, Attunement need) {
		String mark = need.name();
		int slot = daggerSlot(mc, need.dagger());
		if (slot < 0) {
			return new Line(Component.translatable("golemaddons.riftborn.hint.missing", mark, daggerName(need.dagger())), 0xFFFF5555);
		}
		ItemStack dagger = mc.player.getInventory().getItem(slot);
		Attunement current = Attunement.current(need.dagger(), dagger.getHoverName().getString(), lore(dagger));
		boolean holding = mc.player.getInventory().getSelectedSlot() == slot;
		if (current == need) {
			return holding ? new Line(Component.translatable("golemaddons.riftborn.hint.ready", mark), 0xFF55FF55)
					: new Line(Component.translatable("golemaddons.riftborn.hint.hold", daggerName(need.dagger()), slot + 1, mark), 0xFFE0B04A);
		}
		return new Line(Component.translatable("golemaddons.riftborn.hint.switch", daggerName(need.dagger()), mark), 0xFFE0B04A);
	}

	private static String daggerName(Attunement.Dagger d) {
		return d == Attunement.Dagger.FLESHREND ? "Fleshrend" : "Voidfang";
	}

	/** Called by the HUD layer every frame. */
	void draw(GuiGraphicsExtractor g, Minecraft mc) {
		Line l = line;
		if (l == null || mc.options.hideGui || mc.screen != null) return;
		int x = mc.getWindow().getGuiScaledWidth() / 2;
		int y = mc.getWindow().getGuiScaledHeight() / 2 + 14;
		g.centeredText(mc.font, l.text(), x, y, l.color());
	}

	/** The mark of whatever is under the crosshair: its own name, or a name tag floating just above it. */
	static Attunement targetMark(Minecraft mc) {
		Entity target = mc.crosshairPickEntity;
		if (target == null || mc.level == null) return null;
		for (String text : namesAround(mc, target)) {
			Attunement a = Attunement.markIn(text);
			if (a != null) return a;
		}
		return null;
	}

	/**
	 * Name tags belonging to the target, nearest first. The two halves stand close together, so the search area
	 * catches both halves' tags; the one nearest the top of the aimed half is its own.
	 */
	static List<String> namesAround(Minecraft mc, Entity target) {
		record Tag(String text, double distance) {
		}
		List<Tag> tags = new ArrayList<>();
		if (target.hasCustomName()) tags.add(new Tag(target.getCustomName().getString(), -1));
		double tx = target.getX();
		double ty = target.getY() + target.getBbHeight();
		double tz = target.getZ();
		AABB tagArea = target.getBoundingBox().inflate(1.0, 0, 1.0).expandTowards(0, 3.0, 0);
		for (Entity e : mc.level.getEntities(target, tagArea)) {
			String text = e instanceof Display.TextDisplay display ? display.getText().getString()
					: e.hasCustomName() ? e.getCustomName().getString() : null;
			if (text == null || text.isBlank()) continue;
			double dx = e.getX() - tx;
			double dy = e.getY() - ty;
			double dz = e.getZ() - tz;
			tags.add(new Tag(text, dx * dx + dz * dz + dy * dy * 0.25));
		}
		tags.sort(java.util.Comparator.comparingDouble(Tag::distance));
		List<String> out = new ArrayList<>();
		for (Tag t : tags) out.add(t.text());
		return out;
	}

	static int daggerSlot(Minecraft mc, Attunement.Dagger dagger) {
		var inventory = mc.player.getInventory();
		if (dagger.isIn(inventory.getItem(inventory.getSelectedSlot()).getHoverName().getString())) return inventory.getSelectedSlot();
		for (int i = 0; i < 9; i++) {
			if (dagger.isIn(inventory.getItem(i).getHoverName().getString())) return i;
		}
		return -1;
	}

	static List<String> lore(ItemStack stack) {
		List<String> out = new ArrayList<>();
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore != null) for (Component l : lore.lines()) out.add(l.getString());
		return out;
	}

	@Override
	public void fightEnded() {
		line = null;
		actionBar = null;
	}
}
