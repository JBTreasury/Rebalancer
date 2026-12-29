package com.rebalancer.portfolio;

import java.math.BigDecimal;

record Holding(String ticker, BigDecimal quantity, BigDecimal price) {

	BigDecimal marketValue() {
		return quantity.multiply(price);
	}

}
