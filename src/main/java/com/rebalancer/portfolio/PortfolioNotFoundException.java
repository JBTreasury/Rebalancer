package com.rebalancer.portfolio;

import java.util.UUID;

import com.rebalancer.common.ApiException;
import org.springframework.http.HttpStatus;

public class PortfolioNotFoundException extends ApiException {

	public PortfolioNotFoundException(UUID portfolioId) {
		super(HttpStatus.NOT_FOUND, "Portfolio not found", "No portfolio with id " + portfolioId);
	}

}
