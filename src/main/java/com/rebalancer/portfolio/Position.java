package com.rebalancer.portfolio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

@Entity
class Position {

	@Id
	private UUID id;

	private UUID portfolioId;

	private UUID instrumentId;

	@Column(precision = 19, scale = 4)
	private BigDecimal quantity;

	@Column(precision = 19, scale = 4)
	private BigDecimal avgCost;

	// Hibernate adds "where version = ?" to every update and fails if no row matches.
	// It is a Long, not a long, so that null tells Spring Data the row is new.
	@Version
	private Long version;

	protected Position() {
	}

	Position(UUID portfolioId, UUID instrumentId, BigDecimal quantity, BigDecimal avgCost) {
		this.id = UUID.randomUUID();
		this.portfolioId = portfolioId;
		this.instrumentId = instrumentId;
		this.quantity = quantity;
		this.avgCost = avgCost;
	}

	/** An empty position, about to receive its first fill. */
	Position(UUID portfolioId, UUID instrumentId) {
		this(portfolioId, instrumentId, BigDecimal.ZERO, BigDecimal.ZERO);
	}

	/** Buying more moves the average cost towards the new price. */
	void buy(BigDecimal bought, BigDecimal price) {
		BigDecimal newQuantity = quantity.add(bought);
		avgCost = quantity.multiply(avgCost).add(bought.multiply(price)).divide(newQuantity, 4, RoundingMode.HALF_UP);
		quantity = newQuantity;
	}

	/** Selling does not change what the remaining shares cost. */
	void sell(BigDecimal sold) {
		quantity = quantity.subtract(sold);
	}

	UUID getId() {
		return id;
	}

	UUID getPortfolioId() {
		return portfolioId;
	}

	UUID getInstrumentId() {
		return instrumentId;
	}

	BigDecimal getQuantity() {
		return quantity;
	}

	void setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
	}

}
