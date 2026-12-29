package com.rebalancer.instrument;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
class InstrumentPrice {

	@Id
	private UUID instrumentId;

	@Column(precision = 19, scale = 4)
	private BigDecimal price;

	private Instant updatedAt;

	protected InstrumentPrice() {
	}

	InstrumentPrice(UUID instrumentId, BigDecimal price) {
		this.instrumentId = instrumentId;
		this.price = price;
		this.updatedAt = Instant.now();
	}

}
