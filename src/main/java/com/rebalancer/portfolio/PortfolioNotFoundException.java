package com.rebalancer.portfolio;

import java.util.UUID;

public class PortfolioNotFoundException extends RuntimeException {

	public PortfolioNotFoundException(UUID portfolioId) {
		super("No portfolio with id " + portfolioId);
	}

}
