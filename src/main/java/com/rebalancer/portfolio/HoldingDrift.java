package com.rebalancer.portfolio;

import java.math.BigDecimal;

/** Weights and drift are fractions: 0.02 means 2%. Positive drift means over target. */
public record HoldingDrift(String ticker, BigDecimal actualWeight, BigDecimal targetWeight, BigDecimal drift) {
}
