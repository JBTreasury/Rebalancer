package com.rebalancer.orders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.rebalancer.common.Side;

public record OrderView(UUID id, UUID portfolioId, String ticker, Side side, BigDecimal quantity,
		BigDecimal filledQuantity, OrderStatus status, Instant createdAt) {
}
