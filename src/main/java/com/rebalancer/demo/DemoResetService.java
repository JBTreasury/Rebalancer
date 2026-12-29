package com.rebalancer.demo;

import com.rebalancer.common.DemoReset;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Restores the starting data in one transaction, so visitors never see half a reset. */
@Service
class DemoResetService {

	private final ApplicationEventPublisher events;

	DemoResetService(ApplicationEventPublisher events) {
		this.events = events;
	}

	@Transactional
	public void reset() {
		events.publishEvent(new DemoReset());
	}

}
