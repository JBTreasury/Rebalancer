package com.rebalancer.compliance;

import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** No trading, in either direction, of tickers on the restricted list. */
class RestrictedListRule implements ComplianceRule {

	private final Supplier<Set<String>> restrictedTickers;

	RestrictedListRule(Supplier<Set<String>> restrictedTickers) {
		this.restrictedTickers = restrictedTickers;
	}

	@Override
	public String name() {
		return "Restricted list";
	}

	@Override
	public RuleCheck check(ProposedPortfolio portfolio) {
		Set<String> restricted = restrictedTickers.get();
		String found = portfolio.tradedTickers().stream()
				.filter(restricted::contains)
				.sorted()
				.collect(Collectors.joining(", "));
		return found.isEmpty()
				? RuleCheck.pass("No restricted tickers are traded")
				: RuleCheck.fail("Restricted: " + found);
	}

}
