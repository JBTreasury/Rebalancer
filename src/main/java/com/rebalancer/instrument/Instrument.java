package com.rebalancer.instrument;

import java.util.UUID;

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

	protected Instrument() {
		// JPA creates entities through a no-argument constructor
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
