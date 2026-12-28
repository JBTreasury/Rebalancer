package com.rebalancer.market;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Moves the market once a second. Tests turn this off and call the simulation themselves. */
@Component
@ConditionalOnProperty("market.simulator.enabled")
class MarketTicker {

	private final MarketSimulation simulation;

	MarketTicker(MarketSimulation simulation) {
		this.simulation = simulation;
	}

	@Scheduled(fixedRate = 1000, initialDelay = 2000)
	void tick() {
		simulation.tick();
	}

}
