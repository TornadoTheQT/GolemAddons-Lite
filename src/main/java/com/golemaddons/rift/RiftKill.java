package com.golemaddons.rift;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * One kill of yours: the mob, what it dropped and how many of each (empty when it dropped nothing you could see), and
 * when it died.
 */
public record RiftKill(RiftMob mob, Map<RiftDrop, Integer> drops, long atMillis) {
	public RiftKill {
		EnumMap<RiftDrop, Integer> copy = new EnumMap<>(RiftDrop.class);
		copy.putAll(drops);
		drops = Collections.unmodifiableMap(copy);
	}

	public int count(RiftDrop drop) {
		return drops.getOrDefault(drop, 0);
	}

	public boolean dropped() {
		return !drops.isEmpty();
	}
}
