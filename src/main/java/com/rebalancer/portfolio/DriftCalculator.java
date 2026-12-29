package com.rebalancer.portfolio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

/** Pure calculation with no database access, so it can be tested without Spring. */
@Component
class DriftCalculator {

	private static final int WEIGHT_SCALE = 6;

	DriftReport calculate(List<Holding> holdings, BigDecimal cash, Map<String, BigDecimal> targetWeights) {
		// Start every model ticker at zero so stocks not owned yet still appear. TreeMap sorts by ticker.
		Map<String, BigDecimal> values = new TreeMap<>();
		targetWeights.keySet().forEach(ticker -> values.put(ticker, BigDecimal.ZERO));
		holdings.forEach(holding -> values.merge(holding.ticker(), holding.marketValue(), BigDecimal::add));

		BigDecimal totalValue = values.values().stream().reduce(cash, BigDecimal::add);

		List<HoldingDrift> drifts = values.entrySet().stream()
				.map(entry -> {
					BigDecimal actual = weight(entry.getValue(), totalValue);
					BigDecimal target = targetWeights.getOrDefault(entry.getKey(), BigDecimal.ZERO);
					return new HoldingDrift(entry.getKey(), actual, target, actual.subtract(target));
				})
				.toList();

		return new DriftReport(totalValue, weight(cash, totalValue), drifts);
	}

	private static BigDecimal weight(BigDecimal value, BigDecimal totalValue) {
		// An unfunded portfolio has no weights, and dividing by zero would throw
		if (totalValue.signum() == 0) {
			return BigDecimal.ZERO;
		}
		return value.divide(totalValue, WEIGHT_SCALE, RoundingMode.HALF_UP);
	}

}
