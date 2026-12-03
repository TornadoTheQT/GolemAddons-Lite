package com.golemaddons.dungeon;

// Adapted from Lazarus by lauchydev (https://github.com/lauchydev/Lazarus-releases), used with permission.

import com.golemaddons.dungeon.lib.Area;
import com.golemaddons.dungeon.lib.Category;
import com.golemaddons.dungeon.lib.Feature;
import com.golemaddons.dungeon.lib.Message;
import com.golemaddons.dungeon.lib.Toast;
import com.golemaddons.dungeon.lib.BoolSetting;
import com.golemaddons.dungeon.lib.IntSetting;
import com.golemaddons.dungeon.lib.Theme;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Tells you the moment a dungeon run's score reaches the score you're after (300 unless you change it): a line in
 * your chat, a toast, and (unless you switch it off) a title across the screen with a sound, once a run. The score is the one the sidebar shows beside how much is cleared. A message
 * or command of your own can be sent for you at the same moment, to tell your party.
 */
public final class ScoreAlert extends Feature {
	private final IntSetting target = add(new IntSetting("target", "Score", "The score that sets the alert off.", 300, 50, 500, ""));
	private final BoolSetting title = add(new BoolSetting("title", "Title and sound", "Show the score across the middle of the screen, with a sound, so it isn't missed in a fight.", true));

	private final RunScore run = new RunScore();
	private int ticks;

	public ScoreAlert() {
		super("scoreAlert", "Score Alert", "A title, a sound and a chat line when your dungeon run reaches 300 score.", Category.DUNGEONS, false);
	}

	@Override
	public void init() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			// The sidebar is read again once a second, so that's as often as the score can change.
			if (mc.player == null || ++ticks % 20 != 0) return;
			boolean reached = run.reached(RunScore.read(Area.sidebar()), Area.inDungeon(), target.get());
			if (!reached || !enabled()) return;
			say().success(target.get() + " score reached.").send();
			Toast.show("§f" + target.get() + " score §7reached", Theme.GOOD);
			if (title.on()) {
				mc.gui.setTimes(0, 50, 10);
				mc.gui.setSubtitle(Component.literal("§7score reached"));
				mc.gui.setTitle(Component.literal("§a" + target.get()));
				mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1.2f);
			}
		});
	}
}
