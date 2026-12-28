package com.rebalancer.portfolio;

import java.math.BigDecimal;

/** A portfolio with its name, contents and drift, ready to show. */
public record PortfolioOverview(String name, PortfolioSnapshot snapshot, DriftReport drift) {

	public BigDecimal maxDrift() {
		return drift.holdings().stream()
				.map(holding -> holding.drift().abs())
				.max(BigDecimal::compareTo)
				.orElse(BigDecimal.ZERO);
	}

}
