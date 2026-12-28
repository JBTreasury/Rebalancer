package com.rebalancer.dashboard;

import com.rebalancer.market.MarketSimulation;
import com.rebalancer.market.MarketTime;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

@Controller
class MarketGraphQlController {

	private final MarketSimulation simulation;

	MarketGraphQlController(MarketSimulation simulation) {
		this.simulation = simulation;
	}

	@QueryMapping
	MarketNode market() {
		MarketTime now = simulation.now();
		return new MarketNode(now.day(), now.time(), simulation.speed(), simulation.seed(), simulation.recessionActive());
	}

	record MarketNode(int day, String time, int speed, long seed, boolean recessionActive) {
	}

}
