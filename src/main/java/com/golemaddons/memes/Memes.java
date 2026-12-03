package com.golemaddons.memes;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import com.golemaddons.GolemAddonsClient;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.network.chat.Component;

/**
 * The meme pack's startup and commands. The pack is synced in the background each time the game starts.
 * {@code /gameme <category>} plays a random meme of a category, {@code /gameme stop} stops it,
 * {@code /gameme sync} downloads changes now, and {@code /gameme status} says what's there.
 */
public final class Memes {
	private Memes() {
	}

	public static void register() {
		ClientLifecycleEvents.CLIENT_STARTED.register(mc -> MemePack.sync());
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(literal("gameme")
				.then(literal("stop").executes(c -> {
					MemePlayer.stop();
					return 1;
				}))
				.then(literal("sync").executes(c -> {
					MemePack.sync();
					c.getSource().sendFeedback(Component.translatable("golemaddons.memes.syncing"));
					return 1;
				}))
				.then(literal("status").executes(c -> {
					c.getSource().sendFeedback(Component.translatable("golemaddons.memes.status", MemePack.status(),
							String.join(", ", MemePack.manifest().categories().keySet())));
					return 1;
				}))
				.then(argument("category", StringArgumentType.word())
						.suggests((c, b) -> {
							MemePack.manifest().categories().keySet().forEach(b::suggest);
							return b.buildFuture();
						})
						.executes(c -> {
							String category = StringArgumentType.getString(c, "category");
							var s = GolemAddonsClient.config().get().memeMode;
							if (!MemePlayer.play(category, s.volume / 100f, true)) {
								c.getSource().sendError(Component.translatable("golemaddons.memes.none", category));
							}
							return 1;
						}))));
	}
}
