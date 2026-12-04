package com.golemaddons.gametest;

import com.golemaddons.GolemAddonsClient;
import com.golemaddons.config.GolemConfig;
import com.golemaddons.partyfinder.PartyFinderFeature;
import com.golemaddons.terminals.TerminalFeature;
import com.golemaddons.terminals.TerminalPractice;
import com.golemaddons.terminals.TerminalPuzzle;
import com.golemaddons.terminals.TerminalType;
import com.golemaddons.ui.GolemHubScreen;
import com.golemaddons.ui.PartyFinderScreen;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.UUID;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Smoke test in a real client: opens the hub and every feature screen inside a world and takes a screenshot of each,
 * so layout problems (and crashes, e.g. in the player preview) show up without playing.
 */
public class GolemAddonsClientGameTest implements FabricClientGameTest {
	/** Each top-level category card and the feature tiles inside it (tiles that open a screen). */
	private static final String[][] CATEGORIES = {
			{"golemaddons.hub.selling", "golemaddons.hub.mining", "golemaddons.hub.dragon", "golemaddons.hub.pets", "golemaddons.hub.settings"},
			{"golemaddons.hub.qol", "golemaddons.hub.autoclicker", "golemaddons.hub.camera", "golemaddons.hub.terminals", "golemaddons.hub.afk",
					"golemaddons.hub.keybinds"},
			{"golemaddons.hub.combat", "golemaddons.hub.riftborn", "golemaddons.hub.boneswap", "golemaddons.hub.chatcleaner"},
			{"golemaddons.hub.visuals", "golemaddons.hub.scoreboard", "golemaddons.hub.cosmetics", "golemaddons.hub.animations",
					"golemaddons.hub.world", "golemaddons.hub.meme"},
			{"golemaddons.hub.dungeons", "golemaddons.hub.dungeons.map", "golemaddons.hub.dungeons.puzzles", "golemaddons.hub.dungeons.alerts",
					"golemaddons.hub.dungeons.chests"}};

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getClientLevel().waitForChunksRender();
			context.setScreen(() -> new GolemHubScreen(null));
			context.waitTicks(30); // let the entrance animation finish
			context.takeScreenshot("golemaddons-hub");
			themes(context);
			for (String[] category : CATEGORIES) {
				context.setScreen(() -> new GolemHubScreen(null));
				context.waitTicks(30);
				click(context, category[0]);
				context.waitTicks(30);
				context.takeScreenshot(category[0].replace('.', '-'));
				// Every page of the section is one click away in the sidebar.
				for (int i = 1; i < category.length; i++) {
					click(context, category[i]);
					context.waitTicks(10);
					context.takeScreenshot(category[i].replace('.', '-'));
				}
			}
			// Animation presets tab.
			context.setScreen(() -> new GolemHubScreen(null));
			context.waitTicks(30);
			click(context, "golemaddons.hub.visuals");
			context.waitTicks(30);
			click(context, "golemaddons.hub.animations");
			context.waitTicks(10);
			click(context, "golemaddons.animations.tabs", 0.5); // Options, the middle of the three tabs
			context.waitTicks(10);
			context.takeScreenshot("golemaddons-animations-options");
			click(context, "golemaddons.animations.tabs", 0.85); // Presets
			context.waitTicks(10);
			context.takeScreenshot("golemaddons-animations-presets");

			scoreboardPages(context);
			riftbornAndBones(context, world);
			afkHud(context);
			dungeonAndMeme(context, world);

			// Terminals: the Look tab, then every practice terminal solved by clicking the GUI like a player.
			context.setScreen(() -> new GolemHubScreen(null));
			context.waitTicks(30);
			click(context, "golemaddons.hub.qol");
			context.waitTicks(30);
			click(context, "golemaddons.hub.terminals");
			context.waitTicks(10);
			click(context, "golemaddons.terminals.tabs", 0.75);
			context.waitTicks(10);
			context.takeScreenshot("golemaddons-terminals-look");
			context.setScreen(() -> null);
			setTerminals(context, t -> t.othersSaturation = 15);
			for (TerminalType type : TerminalType.values()) {
				solveByClicking(context, type, "golemaddons-terminal-" + type.name().toLowerCase(java.util.Locale.ROOT));
			}
			// The vanilla chest with highlights instead of the compact GUI.
			setTerminals(context, t -> t.customGui = false);
			solveByClicking(context, TerminalType.ORDER, "golemaddons-terminal-highlights");
			setTerminals(context, t -> t.customGui = true);

			// The refresh button in the hub footer: checks for an update and shows the result next to it.
			context.setScreen(() -> new GolemHubScreen(null));
			context.waitTicks(30);
			click(context, "golemaddons.hub.update.button");
			context.waitTicks(60);
			context.takeScreenshot("golemaddons-hub-update-check");
			// The version number opens the Updates screen with the release notes.
			click(context, "golemaddons.hub.version");
			context.waitTicks(10);
			context.takeScreenshot("golemaddons-updates-screen");

			// Party finder, and from it My Party (the create form).
			context.setScreen(() -> new GolemHubScreen(null));
			context.waitTicks(30);
			click(context, "golemaddons.hub.partyfinder");
			context.waitTicks(10);
			context.takeScreenshot("golemaddons-hub-partyfinder");
			click(context, "golemaddons.pf.create");
			context.waitTicks(10);
			context.takeScreenshot("golemaddons-pf-my-party");

			// A populated finder: your party (with a member and a request) and two others.
			context.runOnClient(mc -> PartyFinderFeature.instance().showSampleData(sample(mc.getUser().getProfileId())));
			context.setScreen(() -> new PartyFinderScreen(null));
			context.waitTicks(20);
			context.takeScreenshot("golemaddons-pf-list");
			click(context, "golemaddons.pf.my_party");
			context.waitTicks(10);
			context.takeScreenshot("golemaddons-pf-leading");
			context.setScreen(() -> null);
		}
	}

	/** A Riftborn fight set up with commands: sidebar lines, two sea lanterns, then the anchors message. */
	private static void riftbornAndBones(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		context.setScreen(() -> null); // an open menu pauses the singleplayer server
		context.waitTicks(5);
		server.runCommand("gamerule send_command_feedback false");
		server.runCommand("scoreboard objectives add ga dummy \"DRAGSIM\"");
		server.runCommand("scoreboard objectives setdisplay sidebar ga");
		server.runCommand("team add t1");
		server.runCommand("team modify t1 prefix \"Riftborn Seraph\"");
		server.runCommand("team join t1 boss1");
		server.runCommand("team add t2");
		server.runCommand("team modify t2 prefix \"Slay the boss!\"");
		server.runCommand("team join t2 boss2");
		server.runCommand("scoreboard players set boss1 ga 2");
		server.runCommand("scoreboard players set boss2 ga 1");
		server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 10");
		int[] p = context.computeOnClient(mc -> new int[] {mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()});
		var pos1 = new net.minecraft.core.BlockPos(p[0] + 1, p[1] + 1, p[2] + 5);
		var pos2 = new net.minecraft.core.BlockPos(p[0] - 2, p[1] + 2, p[2] + 6);
		// The anchor search reads the client's world; set the blocks there directly.
		context.runOnClient(mc -> {
			mc.level.setBlock(pos1, net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState(), 3);
			mc.level.setBlock(pos2, net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState(), 3);
		});
		context.waitTicks(20);
		if (!context.computeOnClient(mc -> com.golemaddons.boss.Bosses.active(com.golemaddons.boss.BossType.RIFTBORN_SERAPH))) {
			throw new AssertionError("Riftborn fight not recognised from the sidebar");
		}
		server.runCommand("tellraw @a \"It hangs itself on 2 anchors. Shoot every one with a bow.\"");
		context.waitTicks(20);
		int found = context.computeOnClient(mc -> com.golemaddons.boss.Bosses.anchorCount());
		if (found != 2) {
			String seen = context.computeOnClient(mc -> mc.level.getBlockState(pos1) + " / " + mc.level.getBlockState(pos2) + " player " + mc.player.blockPosition()
					+ " minY " + mc.level.getMinY() + " maxY " + mc.level.getMaxY());
			throw new AssertionError("expected 2 anchors, found " + found + ": " + seen);
		}
		context.takeScreenshot("golemaddons-riftborn-anchors");
		// takeScreenshot renders its own frame outside the game loop, which skips gizmos (outlines); save a frame the
		// game rendered itself instead.
		context.runOnClient(mc -> net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget(), image -> {
			try (image) {
				image.writeToFile(mc.gameDirectory.toPath().resolve("screenshots/golemaddons-riftborn-anchors-live.png"));
			} catch (java.io.IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
		}));
		context.waitTicks(5);
		context.runOnClient(mc -> mc.level.setBlock(pos1, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3));
		context.waitTicks(10);
		found = context.computeOnClient(mc -> com.golemaddons.boss.Bosses.anchorCount());
		if (found != 1) throw new AssertionError("a broken anchor should lose its outline, still " + found);
		// The custom scoreboard over this sidebar, in every theme.
		for (var theme : com.golemaddons.scoreboard.ScoreboardTheme.values()) {
			context.runOnClient(mc -> {
				GolemConfig next = GolemAddonsClient.config().get().copy();
				next.scoreboard.enabled = true;
				next.scoreboard.theme = theme.name();
				GolemAddonsClient.config().save(next);
			});
			context.waitTicks(3);
			if (context.computeOnClient(mc -> com.golemaddons.scoreboard.ScoreboardFeature.model()) == null) {
				throw new AssertionError("custom scoreboard has no model with a sidebar showing");
			}
			context.takeScreenshot("golemaddons-scoreboard-" + theme.name().toLowerCase(java.util.Locale.ROOT));
		}
		// "Hide server's": other renderers see no sidebar, GolemAddons still does.
		boolean hidden = context.computeOnClient(mc -> mc.level.getScoreboard()
				.getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR) == null);
		if (!hidden) throw new AssertionError("server sidebar still visible to other renderers");
		if (!context.computeOnClient(mc -> com.golemaddons.boss.Bosses.active(com.golemaddons.boss.BossType.RIFTBORN_SERAPH))) {
			throw new AssertionError("boss helpers lost the sidebar while it is hidden");
		}
		// Disable debuffs: blindness and nausea on, their screen effects off.
		server.runCommand("effect give @a minecraft:blindness 30 0 true");
		server.runCommand("effect give @a minecraft:nausea 30 0 true");
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.render.disableDebuffs = true;
			GolemAddonsClient.config().save(next);
		});
		context.waitTicks(40);
		float nausea = context.computeOnClient(mc -> mc.player.getEffectBlendFactor(net.minecraft.world.effect.MobEffects.NAUSEA, 1f));
		boolean blind = context.computeOnClient(mc -> mc.player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS));
		if (!blind || nausea != 0f) throw new AssertionError("debuffs: blind=" + blind + " nausea blend=" + nausea);
		context.takeScreenshot("golemaddons-debuffs-hidden");
		server.runCommand("effect clear @a");
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.render.disableDebuffs = false;
			GolemAddonsClient.config().save(next);
		});
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.scoreboard.enabled = false;
			GolemAddonsClient.config().save(next);
		});
		server.runCommand("scoreboard objectives remove ga");
		context.waitTicks(10);
		if (context.computeOnClient(mc -> com.golemaddons.boss.Bosses.anchorCount()) != 0) throw new AssertionError("outlines left after the fight");

		// Bonemerang HUD: three Bonemerangs in the hotbar.
		server.runCommand("item replace entity @p hotbar.2 with minecraft:bone[custom_name=\"Bonemerang\"]");
		server.runCommand("item replace entity @p hotbar.4 with minecraft:bone[custom_name=\"Bonemerang\"]");
		server.runCommand("item replace entity @p hotbar.6 with minecraft:bone[custom_name=\"Heroic Bonemerang\"]");
		context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(8));
		context.waitTicks(10);
		context.takeScreenshot("golemaddons-bonemerang-hud");
		int end = context.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
		if (end != 8) throw new AssertionError("the selected slot changed to " + (end + 1));

		// Pet seller: a legendary and an epic pet; only legendary picked.
		server.runCommand("item replace entity @p inventory.10 with minecraft:bone[custom_name=[{\"text\":\"[Lvl 5] \",\"color\":\"gray\",\"italic\":false},{\"text\":\"Wolf\",\"color\":\"gold\"}]]");
		server.runCommand("item replace entity @p inventory.11 with minecraft:bone[custom_name=[{\"text\":\"[Lvl 5] \",\"color\":\"gray\",\"italic\":false},{\"text\":\"Bee\",\"color\":\"dark_purple\"}]]");
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.petSeller.legendary = true;
			GolemAddonsClient.config().save(next);
		});
		context.waitTicks(5);
		boolean[] pets = context.computeOnClient(mc -> {
			var rules = com.golemaddons.autosell.AutoSellRules.from(GolemAddonsClient.config().get());
			var inv = mc.player.getInventory();
			return new boolean[] {rules.pets().matches(inv.getItem(19)), rules.pets().matches(inv.getItem(20))};
		});
		if (!pets[0] || pets[1]) throw new AssertionError("pet seller: legendary=" + pets[0] + " epic=" + pets[1]);
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.petSeller.legendary = false;
			GolemAddonsClient.config().save(next);
		});
	}

	private static void afkHud(ClientGameTestContext context) {
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.afk.hudAlways = true;
			GolemAddonsClient.config().save(next);
			var f = com.golemaddons.afk.AfkFeature.instance();
			f.testReward("Old Dragon");
			f.testReward("Old Dragon");
			f.testReward("Superior Dragon");
		});
		context.waitTicks(5);
		context.takeScreenshot("golemaddons-afk-hud");
		setAfk(context, false);
	}

	private static void setAfk(ClientGameTestContext context, boolean always) {
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.afk.hudAlways = always;
			GolemAddonsClient.config().save(next);
		});
	}

	private static void setTerminals(ClientGameTestContext context, java.util.function.Consumer<GolemConfig.Terminals> change) {
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			change.accept(next.terminals);
			if (!GolemAddonsClient.config().save(next)) throw new AssertionError("config not saved");
		});
	}

	/**
	 * Opens a practice terminal and solves it through the real GUI: the cursor goes to the next highlighted tile
	 * and clicks it with the button the hint shows. Fails on any wrong click or if it never finishes.
	 */
	private static void solveByClicking(ClientGameTestContext context, TerminalType type, String screenshot) {
		context.runOnClient(mc -> TerminalPractice.start(java.util.List.of(type)));
		context.waitTicks(5);
		TerminalPuzzle puzzle = context.computeOnClient(mc -> TerminalPractice.current().puzzle());
		if (screenshot != null) context.takeScreenshot(screenshot);
		for (int tick = 0; !context.computeOnClient(mc -> puzzle.solved()); tick++) {
			if (tick > 1200) throw new AssertionError(type + " was not solved");
			double[] target = context.computeOnClient(mc -> {
				double[] t = TerminalFeature.nextTarget();
				if (t == null) return null;
				double scale = mc.getWindow().getGuiScale();
				return new double[] {t[0] * scale, t[1] * scale, t[2]};
			});
			if (target == null) {
				context.waitTick();
				continue;
			}
			context.getInput().setCursorPos(target[0], target[1]);
			context.waitTick();
			context.getInput().pressMouse(target[2] > 0 ? GLFW.GLFW_MOUSE_BUTTON_RIGHT : GLFW.GLFW_MOUSE_BUTTON_LEFT);
			context.waitTicks(2);
		}
		int misclicks = context.computeOnClient(mc -> puzzle.misclicks());
		if (misclicks != 0) throw new AssertionError(type + ": " + misclicks + " wrong clicks");
		context.waitTicks(15); // the practice run closes its screen once done
		if (context.computeOnClient(mc -> mc.screen instanceof TerminalPractice.PracticeScreen)) {
			throw new AssertionError(type + ": practice screen still open after solving");
		}
	}

	private static JsonObject sample(UUID me) {
		String you = me.toString().replace("-", "");
		long now = System.currentTimeMillis();
		String json = """
				{"t":"parties","you":"%1$s","parties":[
				 {"id":"aaaaaaaaaa","type":"gdrag","name":"Gold farm, chill","desc":"Need a stun and a mage. 300+ only","max":5,"size":2,
				  "roles":{"stun":1,"mage":1},"open":{"stun":1,"mage":1},"autoAccept":false,"status":"open",
				  "leader":{"uuid":"%1$s","name":"You"},"members":[{"uuid":"%2$s","name":"Steve","role":"term"}],"createdAt":%3$d,"leaderOnline":true},
				 {"id":"bbbbbbbbbb","type":"ndrag","name":"Quick NDrag runs","desc":"","max":4,"size":3,"roles":{},"open":{},
				  "autoAccept":true,"status":"open","leader":{"uuid":"%4$s","name":"Alex"},
				  "members":[{"uuid":"%5$s","name":"Notch","role":null},{"uuid":"%6$s","name":"Jeb_","role":"melee"}],
				  "createdAt":%7$d,"leaderOnline":true},
				 {"id":"cccccccccc","type":"gdrag","name":"Sweaty gold","desc":"Full send","max":2,"size":2,"roles":{},"open":{},
				  "autoAccept":false,"status":"full","leader":{"uuid":"%8$s","name":"Dinnerbone"},
				  "members":[{"uuid":"%9$s","name":"Grumm","role":"support"}],"createdAt":%10$d,"leaderOnline":false}],
				 "requests":[{"id":"7","party":"aaaaaaaaaa","uuid":"%11$s","name":"Herobrine","role":"stun","at":%3$d}],"pending":[]}
				""".formatted(you, "1".repeat(32), now - 120_000, "2".repeat(32), "3".repeat(32), "4".repeat(32), now - 30_000,
				"5".repeat(32), "6".repeat(32), now - 4_000_000, "7".repeat(32));
		return JsonParser.parseString(json).getAsJsonObject();
	}

	/** Scoreboard editor tabs and a long page scrolled in the section pane. */
	private static void scoreboardPages(ClientGameTestContext context) {
		context.setScreen(() -> new GolemHubScreen(null));
		context.waitTicks(30);
		click(context, "golemaddons.hub.visuals");
		context.waitTicks(20);
		click(context, "golemaddons.hub.scoreboard");
		context.waitTicks(10);
		click(context, "golemaddons.scoreboard.tabs", 0.5);
		context.waitTicks(15);
		context.takeScreenshot("golemaddons-scoreboard-background");
		click(context, "golemaddons.scoreboard.tabs", 0.85);
		context.waitTicks(15);
		context.takeScreenshot("golemaddons-scoreboard-text");
		click(context, "golemaddons.scoreboard.tabs", 0.15);
		context.waitTicks(10);
	}

	/** Clicks the hub card whose title is {@code key} (cards are custom widgets, so find them by their label). */
	private static void click(ClientGameTestContext context, String key) {
		click(context, key, 0.5);
	}

	/** Clicks the widget labelled {@code key} at {@code fraction} of its width. */
	private static void click(ClientGameTestContext context, String key, double fraction) {
		double[] pos = context.computeOnClient(mc -> {
			double scale = mc.getWindow().getGuiScale();
			double[] found = find(mc.screen, key, fraction, 0, 0, scale);
			// Section screens show their page in a pane: look there too.
			if (found == null && mc.screen instanceof com.golemaddons.ui.PaneHost host && host.page() != null) {
				found = find(host.page(), key, fraction, host.pageOffsetX(), host.pageOffsetY(), scale);
			}
			if (found == null) throw new AssertionError("No card " + key);
			return found;
		});
		context.getInput().setCursorPos(pos[0], pos[1]);
		context.waitTick();
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
	}

	private static double[] find(net.minecraft.client.gui.screens.Screen screen, String key, double fraction, int ox, int oy, double scale) {
		for (var child : screen.children()) {
			if (child instanceof AbstractWidget w && w.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(key)) {
				return new double[] {(ox + w.getX() + w.getWidth() * fraction) * scale, (oy + w.getY() + w.getHeight() / 2.0) * scale};
			}
		}
		return null;
	}

	/** The hub in every theme, and the picker on it moving to the next theme. */
	private static void themes(ClientGameTestContext context) {
		for (var theme : com.golemaddons.theme.ModTheme.values()) {
			setTheme(context, theme);
			context.setScreen(() -> new GolemHubScreen(null));
			context.waitTicks(30);
			context.takeScreenshot("golemaddons-hub-theme-" + theme.name().toLowerCase(java.util.Locale.ROOT));
		}
		setTheme(context, com.golemaddons.theme.ModTheme.DEFAULT);
		context.setScreen(() -> new GolemHubScreen(null));
		context.waitTicks(30);
		click(context, "golemaddons.hub.theme");
		context.waitTicks(5);
		var now = context.computeOnClient(mc -> com.golemaddons.theme.Themes.theme());
		if (now != com.golemaddons.theme.ModTheme.AURORA) throw new AssertionError("theme picker went to " + now);
		setTheme(context, com.golemaddons.theme.ModTheme.DEFAULT);
	}

	private static void setTheme(ClientGameTestContext context, com.golemaddons.theme.ModTheme theme) {
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.theme = theme.name();
			GolemAddonsClient.config().save(next);
		});
	}

	/**
	 * In a dungeon with the custom scoreboard hiding the server's: the dungeon is still recognised and the map HUD
	 * still draws. Then in the Rift: a Golden Eye drop line reaches Meme Mode's hook with its count.
	 */
	private static void dungeonAndMeme(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		context.setScreen(() -> null);
		context.waitTicks(5);
		server.runCommand("scoreboard objectives add dg dummy \"DRAGSIM\"");
		server.runCommand("scoreboard objectives setdisplay sidebar dg");
		server.runCommand("team add d1");
		server.runCommand("team modify d1 prefix \"The Catacombs (F1)\"");
		server.runCommand("team join d1 dungeon1");
		server.runCommand("team add d2");
		server.runCommand("team modify d2 prefix \"[M] Friend 7,549\u2764\"");
		server.runCommand("team join d2 mate1");
		server.runCommand("scoreboard players set dungeon1 dg 5");
		server.runCommand("scoreboard players set mate1 dg 4");
		server.runCommand("give @p minecraft:filled_map[minecraft:map_id=0]");
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.scoreboard.enabled = true;
			next.scoreboard.hideVanilla = true;
			next.dungeons.enabled = true;
			GolemAddonsClient.config().save(next);
		});
		context.waitTicks(45);
		boolean hidden = context.computeOnClient(mc -> mc.level.getScoreboard().getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR) == null);
		if (!hidden) throw new AssertionError("the server's sidebar should be hidden");
		if (!context.computeOnClient(mc -> com.golemaddons.dungeon.lib.Area.inDungeon())) {
			throw new AssertionError("dungeon not recognised while the sidebar is hidden: " + context.computeOnClient(mc -> com.golemaddons.dungeon.lib.Area.sidebar()));
		}
		context.takeScreenshot("golemaddons-dungeon-hud");

		// The Rift: Meme Mode on, a drop line, the hook hears it.
		server.runCommand("team modify d1 prefix \"The Rift\"");
		java.util.List<com.golemaddons.rift.RiftKill> kills = new java.util.concurrent.CopyOnWriteArrayList<>();
		context.runOnClient(mc -> {
			com.golemaddons.rift.MemeHooks.onKill(kills::add);
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.memeMode.enabled = true;
			GolemAddonsClient.config().save(next);
		});
		context.waitTicks(25);
		// As the server sends Golden Eyes: no Magic Find on the line, one line per eye.
		server.runCommand("tellraw @a \"EPIC DROP! Golden Eye\"");
		server.runCommand("tellraw @a \"EPIC DROP! Golden Eye\"");
		context.waitTicks(40);
		if (kills.size() != 1 || kills.getFirst().count(com.golemaddons.rift.RiftDrop.GOLDEN_EYE) != 2) {
			throw new AssertionError("Meme Mode hook heard " + kills);
		}
		context.waitTicks(4);
		context.takeScreenshot("golemaddons-meme-splash");

		// A spawn: the server's personal title and subtitle are one spawn, heard once.
		java.util.List<com.golemaddons.rift.RiftMob> spawns = new java.util.concurrent.CopyOnWriteArrayList<>();
		context.runOnClient(mc -> com.golemaddons.rift.MemeHooks.onSpawn(spawns::add));
		server.runCommand("title @a subtitle \"A Special Zealot has spawned nearby!\"");
		server.runCommand("title @a title \"Special Zealot\"");
		context.waitTicks(10);
		if (spawns.size() != 1 || spawns.getFirst() != com.golemaddons.rift.RiftMob.SPECIAL_ZEALOT) throw new AssertionError("spawn hook heard " + spawns);
		context.takeScreenshot("golemaddons-meme-spawn");
		server.runCommand("title @a clear");

		// A kill made at range: the server's damage event names you as the cause (as for a scythe bolt), no melee hit.
		kills.clear();
		server.runCommand("summon minecraft:enderman ~3 ~ ~ {CustomName:'\"Special Zealot\"',NoAI:1b}");
		context.waitTicks(5);
		server.runCommand("damage @e[type=minecraft:enderman,limit=1,sort=nearest] 1000 minecraft:player_attack by @p");
		server.runCommand("tellraw @a \"▍ Special Zealot 90.49 → Golden Eye · ✔ Warden Catalyst · Rift Pass 80.37\"");
		server.runCommand("tellraw @a \"EPIC DROP! Golden Eye\"");
		server.runCommand("tellraw @a \"EPIC DROP! Warden Catalyst\"");
		context.waitTicks(50);
		if (kills.size() != 1 || kills.getFirst().mob() != com.golemaddons.rift.RiftMob.SPECIAL_ZEALOT
				|| kills.getFirst().count(com.golemaddons.rift.RiftDrop.GOLDEN_EYE) != 1
				|| kills.getFirst().count(com.golemaddons.rift.RiftDrop.WARDEN_CATALYST) != 1
				|| kills.getFirst().count(com.golemaddons.rift.RiftDrop.RIFT_PASS) != 0) {
			throw new AssertionError("ranged Special Zealot kill heard as " + kills);
		}

		// Glacial Scythe: its ice particles are hidden, anything else isn't.
		boolean snow = context.computeOnClient(mc -> com.golemaddons.combat.ScytheBeam.hides(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE, 0, 64, 0));
		boolean flame = context.computeOnClient(mc -> com.golemaddons.combat.ScytheBeam.hides(net.minecraft.core.particles.ParticleTypes.FLAME, 0, 64, 0));
		if (!snow || flame) throw new AssertionError("scythe particles: snowflake hidden " + snow + ", flame hidden " + flame);

		// The meme pack: downloaded in the background at startup; a meme plays its sound and shows its GIF.
		for (int i = 0; i < 90 && !context.computeOnClient(mc -> com.golemaddons.memes.MemePlayer.has("terrible")); i++) context.waitTicks(20);
		if (!context.computeOnClient(mc -> com.golemaddons.memes.MemePlayer.has("terrible"))) {
			throw new AssertionError("meme pack not downloaded: " + context.computeOnClient(mc -> com.golemaddons.memes.MemePack.status()));
		}
		context.runOnClient(mc -> com.golemaddons.memes.MemePlayer.play("terrible", 0.5f, true));
		context.waitTicks(15);
		if (!context.computeOnClient(mc -> com.golemaddons.memes.MemePlayer.showing())) throw new AssertionError("meme GIF not showing");
		context.takeScreenshot("golemaddons-meme-pack-gif");
		context.runOnClient(mc -> com.golemaddons.memes.MemePlayer.stop());
		server.runCommand("scoreboard objectives remove dg");
		context.runOnClient(mc -> {
			GolemConfig next = GolemAddonsClient.config().get().copy();
			next.memeMode.enabled = false;
			next.scoreboard.enabled = false;
			GolemAddonsClient.config().save(next);
		});
	}
}
