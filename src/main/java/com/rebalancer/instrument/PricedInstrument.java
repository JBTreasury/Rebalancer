package com.rebalancer.instrument;

import java.math.BigDecimal;
import java.util.UUID;

/** An instrument with its latest price. This is what other modules see instead of the entities. */
public record PricedInstrument(
		UUID id,
		String ticker,
		String name,
		UUID issuerId,
		String sector,
		int lotSize,
		boolean issuerLimitExempt,
		BigDecimal price,
		BigDecimal volatility,
		BigDecimal expectedGrowth) {
}
