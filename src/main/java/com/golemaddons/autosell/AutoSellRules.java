package com.golemaddons.autosell;

import com.golemaddons.config.GolemConfig;
import com.golemaddons.dragon.DragonCatalog;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Immutable, compiled snapshot of everything the sell highlights show: Mining rules, Dragon Seller and Pet Seller
 * picks, and the shared selling settings.
 */
public record AutoSellRules(ItemMatcher matcher, PetSelling pets, RuleValidator.Result titleResult, boolean protectHotbar) {
	public static final AutoSellRules DISABLED = new AutoSellRules(
			ItemMatcher.EMPTY, PetSelling.NONE, RuleValidator.validateScreenTitlePattern(""), true);

	public static AutoSellRules from(GolemConfig config) {
		List<SellRule> all = new ArrayList<>(config.miningAutoSell.rules);
		all.addAll(DragonCatalog.rulesFor(config.dragonSeller));
		return new AutoSellRules(
				ItemMatcher.compileEnabled(all),
				pets(config.petSeller),
				RuleValidator.validateScreenTitlePattern(config.selling.sellScreenTitlePattern),
				config.selling.protectHotbar);
	}

	static PetSelling pets(GolemConfig.PetSeller p) {
		if (p == null || !p.enabled) return PetSelling.NONE;
		java.util.Set<PetRarity> set = java.util.EnumSet.noneOf(PetRarity.class);
		for (PetRarity r : PetRarity.values()) if (p.sells(r)) set.add(r);
		return PetSelling.of(set, p.maxLevel);
	}

	/** Nothing to sell: no enabled rules and no pets picked. */
	public boolean sellsNothing() {
		return matcher.isEmpty() && pets.isEmpty();
	}

	/** True when the plain-text screen title fully matches the configured, valid sell-screen pattern. */
	public boolean isSellScreenTitle(String rawTitle) {
		Pattern title = titleResult.pattern();
		if (title == null) {
			return false;
		}
		String name = NameNormalizer.normalize(rawTitle);
		return name != null && RuleValidator.fullMatch(title, name) == RuleValidator.MatchOutcome.MATCH;
	}
}
