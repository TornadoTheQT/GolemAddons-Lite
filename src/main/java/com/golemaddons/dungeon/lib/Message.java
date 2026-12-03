package com.golemaddons.dungeon.lib;

import com.golemaddons.theme.Themes;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** A chat line from a dungeon feature, built in parts and coloured from the theme, behind the "GA »" tag. */
public final class Message {
	private final MutableComponent text;

	private Message(MutableComponent start) {
		this.text = start;
	}

	public static Message brief() {
		var p = Themes.current();
		return new Message(Component.empty().append(Component.literal("GA").withColor(p.accent() & 0xFFFFFF))
				.append(Component.literal(" » ").withColor(p.faint() & 0xFFFFFF)));
	}

	private Message part(String s, int argb) {
		text.append(Component.literal(s).withColor(argb & 0xFFFFFF));
		return this;
	}

	public Message info(String s) {
		return part(s, Themes.current().muted());
	}

	public Message highlight(String s) {
		return part(s, Themes.current().accent2());
	}

	public Message success(String s) {
		return part(s, Themes.current().good());
	}

	public Message warning(String s) {
		return part(s, Themes.current().warn());
	}

	public Message error(String s) {
		return part(s, Themes.current().bad());
	}

	public void send() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) mc.player.sendSystemMessage(text);
	}
}
