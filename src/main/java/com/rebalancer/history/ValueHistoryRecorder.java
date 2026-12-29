package com.rebalancer.history;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Records a point every second, in step with the simulated market. */
@Component
@ConditionalOnProperty("market.simulator.enabled")
class ValueHistoryRecorder {

	private final ValueHistory history;

	ValueHistoryRecorder(ValueHistory history) {
		this.history = history;
	}

	@Scheduled(fixedDelay = 1000, initialDelay = 2500)
	void record() {
		history.record();
	}

	@Scheduled(fixedDelay = 60_000)
	void trim() {
		history.trim();
	}

}
