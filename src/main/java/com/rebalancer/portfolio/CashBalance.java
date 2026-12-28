package com.rebalancer.portfolio;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

@Entity
class CashBalance {

	@Id
	private UUID portfolioId;

	@Column(precision = 19, scale = 4)
	private BigDecimal amount;

	@Version
	private Long version;

	protected CashBalance() {
	}

	void add(BigDecimal change) {
		amount = amount.add(change);
	}

	UUID getPortfolioId() {
		return portfolioId;
	}

	BigDecimal getAmount() {
		return amount;
	}

}
