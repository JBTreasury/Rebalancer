package com.rebalancer.portfolio;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
class Portfolio {

	@Id
	private UUID id;

	private String name;

	private UUID modelId;

	protected Portfolio() {
	}

	UUID getId() {
		return id;
	}

	String getName() {
		return name;
	}

	UUID getModelId() {
		return modelId;
	}

}
