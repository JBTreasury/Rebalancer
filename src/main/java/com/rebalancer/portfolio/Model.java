package com.rebalancer.portfolio;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** A target mix that portfolios follow, such as Growth. */
@Entity
class Model {

	@Id
	private UUID id;

	private String name;

	protected Model() {
	}

	UUID getId() {
		return id;
	}

	String getName() {
		return name;
	}

}
