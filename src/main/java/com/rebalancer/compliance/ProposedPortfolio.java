package com.rebalancer.compliance;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** What a portfolio would look like after its proposed trades. */
public record ProposedPortfolio(BigDecimal totalValue, List<Holding> holdings, List<String> tradedTickers) {

	public record Holding(String ticker, UUID issuerId, boolean issuerLimitExempt, BigDecimal marketValue) {
	}

}
