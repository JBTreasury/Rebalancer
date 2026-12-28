package com.rebalancer.rebalance;

import java.math.BigDecimal;
import java.util.UUID;

import com.rebalancer.common.Side;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** One suggested trade, at the price seen when it was proposed. */
@Embeddable
public record ProposedTrade(
		UUID instrumentId,
		String ticker,
		@Enumerated(EnumType.STRING) Side side,
		@Column(precision = 19, scale = 4) BigDecimal quantity,
		@Column(precision = 19, scale = 4) BigDecimal price) {

	BigDecimal value() {
		return quantity.multiply(price);
	}

}
