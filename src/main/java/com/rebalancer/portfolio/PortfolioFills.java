package com.rebalancer.portfolio;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;

/**
 * Applies fills to positions and cash, trying again if two happen at the same moment.
 *
 * <p>The retry is in a separate class from the transaction on purpose. After a conflict the whole
 * transaction must start over with fresh data, so the retry has to be outside it.
 */
@Service
class PortfolioFills {

	private final PortfolioFillTransaction transaction;

	PortfolioFills(PortfolioFillTransaction transaction) {
		this.transaction = transaction;
	}

	// The first exception means someone else changed the row; the second, that both created the position
	@Retryable(includes = { OptimisticLockingFailureException.class, DataIntegrityViolationException.class },
			maxRetries = 5, delay = 20, jitter = 10)
	void apply(PortfolioFill fill) {
		transaction.apply(fill);
	}

}
