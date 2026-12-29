package com.rebalancer.portfolio;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;

@Entity
@IdClass(ModelWeight.Key.class)
class ModelWeight {

	@Id
	private UUID modelId;

	@Id
	private UUID instrumentId;

	@Column(precision = 7, scale = 6)
	private BigDecimal targetWeight;

	protected ModelWeight() {
	}

	UUID getInstrumentId() {
		return instrumentId;
	}

	BigDecimal getTargetWeight() {
		return targetWeight;
	}

	/** The table's two-column primary key. */
	record Key(UUID modelId, UUID instrumentId) implements Serializable {
	}

}
