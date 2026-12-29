package com.rebalancer.demo;

import com.rebalancer.common.ApiException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Strangers share the demo, so it starts fresh every night. */
@Component
class NightlyReset {

	private final DemoResetService demo;

	NightlyReset(DemoResetService demo) {
		this.demo = demo;
	}

	// Tries again while orders are still filling
	@Scheduled(cron = "0 0 8 * * *", zone = "UTC")
	@Retryable(includes = ApiException.class, maxRetries = 10, delay = 15_000)
	void reset() {
		demo.reset();
	}

}
