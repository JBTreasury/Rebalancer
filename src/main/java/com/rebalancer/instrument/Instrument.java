package com.rebalancer.instrument;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
class Instrument {

	@Id
	private UUID id;

	private String ticker;

	private String name;

	private UUID issuerId;

	private String sector;

	private int lotSize;

	private boolean issuerLimitExempt;

	@Column(precision = 6, scale = 4)
	private BigDecimal volatility;

	@Column(precision = 6, scale = 4)
	private BigDecimal expectedGrowth;

	protected Instrument() {
		// JPA creates entities through a no-argument constructor
	}

	Instrument(NewInstrument source) {
		this.id = UUID.randomUUID();
		this.ticker = source.ticker();
		this.name = source.name();
		this.issuerId = UUID.randomUUID();
		this.sector = source.sector();
		this.lotSize = source.lotSize();
		this.volatility = source.volatility();
		this.expectedGrowth = source.expectedGrowth();
	}

	UUID getId() {
		return id;
	}

	String getTicker() {
		return ticker;
	}

	String getName() {
		return name;
	}

	UUID getIssuerId() {
		return issuerId;
	}

	String getSector() {
		return sector;
	}

	int getLotSize() {
		return lotSize;
	}

	boolean isIssuerLimitExempt() {
		return issuerLimitExempt;
	}

}
