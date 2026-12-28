package com.rebalancer.instrument;

import java.math.BigDecimal;

/** What the catalog needs to add an instrument that has just started trading. */
public record NewInstrument(String ticker, String name, String sector, int lotSize, BigDecimal price,
		BigDecimal volatility, BigDecimal expectedGrowth) {
}
