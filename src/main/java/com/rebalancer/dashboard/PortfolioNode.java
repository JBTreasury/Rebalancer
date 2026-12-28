package com.rebalancer.dashboard;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.rebalancer.portfolio.HoldingDrift;
import com.rebalancer.portfolio.PortfolioOverview;

/** The fields of the GraphQL Portfolio type that come from one place. The rest are loaded on request. */
record PortfolioNode(UUID id, String name, BigDecimal totalValue, BigDecimal cashWeight, BigDecimal maxDrift,
		List<HoldingNode> holdings) {

	record HoldingNode(String ticker, String name, String sector, Volatility volatility, BigDecimal price,
			BigDecimal quantity, BigDecimal weight, BigDecimal targetWeight, BigDecimal drift) {
	}

	static PortfolioNode from(PortfolioOverview overview) {
		Map<String, HoldingDrift> drifts = overview.drift().holdings().stream()
				.collect(Collectors.toMap(HoldingDrift::ticker, Function.identity()));
		List<HoldingNode> holdings = overview.snapshot().lines().stream()
				.map(line -> {
					HoldingDrift drift = drifts.get(line.instrument().ticker());
					return new HoldingNode(line.instrument().ticker(), line.instrument().name(),
							line.instrument().sector(), Volatility.of(line.instrument().volatility()),
							line.instrument().price(), line.quantity(), drift.actualWeight(), drift.targetWeight(),
							drift.drift());
				})
				.toList();
		return new PortfolioNode(overview.snapshot().portfolioId(), overview.name(), overview.drift().totalValue(),
				overview.drift().cashWeight(), overview.maxDrift(), holdings);
	}

}
