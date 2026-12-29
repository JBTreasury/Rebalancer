package com.rebalancer.portfolio;

import java.math.BigDecimal;
import java.util.UUID;

import com.rebalancer.common.Side;

record PortfolioFill(String execId, UUID portfolioId, String ticker, Side side, BigDecimal quantity, BigDecimal price) {

	BigDecimal value() {
		return quantity.multiply(price);
	}

}
