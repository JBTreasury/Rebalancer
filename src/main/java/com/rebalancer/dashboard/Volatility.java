package com.rebalancer.dashboard;

import java.math.BigDecimal;

/** A yearly volatility in words, for the badge next to each ticker. */
enum Volatility {

	CALM, MODERATE, JUMPY;

	private static final BigDecimal MODERATE_FROM = new BigDecimal("0.20");

	private static final BigDecimal JUMPY_FROM = new BigDecimal("0.35");

	static Volatility of(BigDecimal yearlyVolatility) {
		if (yearlyVolatility.compareTo(JUMPY_FROM) >= 0) {
			return JUMPY;
		}
		return yearlyVolatility.compareTo(MODERATE_FROM) >= 0 ? MODERATE : CALM;
	}

}
