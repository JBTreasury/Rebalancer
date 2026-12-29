package com.rebalancer.orders;

import java.math.BigDecimal;
import java.util.UUID;

import com.rebalancer.common.Side;

public record NewOrder(String clientOrderId, UUID portfolioId, UUID instrumentId, String ticker, Side side,
		BigDecimal quantity) {
}
