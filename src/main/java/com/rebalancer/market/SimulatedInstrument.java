package com.rebalancer.market;

import java.math.BigDecimal;

/** Volatility and expected growth are yearly fractions: 0.40 is 40%. */
record SimulatedInstrument(String ticker, String sector, BigDecimal price, double volatility, double expectedGrowth) {

	boolean isStock() {
		return !isGold() && !isTreasury();
	}

	boolean isGold() {
		return sector.equals("Gold");
	}

	boolean isTreasury() {
		return sector.equals("Treasuries");
	}

}
