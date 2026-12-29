package com.rebalancer.portfolio;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.rebalancer.instrument.PricedInstrument;

/** What a portfolio holds, what it should hold, and what everything costs right now. */
public record PortfolioSnapshot(UUID portfolioId, BigDecimal cash, List<Line> lines) {

	public BigDecimal totalValue() {
		return lines.stream().map(Line::marketValue).reduce(cash, BigDecimal::add);
	}

	/** One instrument that is held, targeted, or both. */
	public record Line(PricedInstrument instrument, BigDecimal quantity, BigDecimal targetWeight) {

		public BigDecimal marketValue() {
			return quantity.multiply(instrument.price());
		}

	}

}
