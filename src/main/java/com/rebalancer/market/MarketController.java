package com.rebalancer.market;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/market")
class MarketController {

	private final MarketEventService events;

	private final MarketSimulation simulation;

	MarketController(MarketEventService events, MarketSimulation simulation) {
		this.events = events;
		this.simulation = simulation;
	}

	// 202 Accepted: the effects play out over the following ticks
	@PostMapping("/events")
	@ResponseStatus(HttpStatus.ACCEPTED)
	void trigger(@Valid @RequestBody EventRequest request) {
		events.trigger(request.type());
	}

	@PutMapping("/speed")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void setSpeed(@Valid @RequestBody SpeedRequest request) {
		simulation.setSpeed(request.tradingMinutesPerSecond());
	}

	record EventRequest(@NotNull MarketEvent type) {
	}

	record SpeedRequest(@Min(1) @Max(10) int tradingMinutesPerSecond) {
	}

}
