package com.rebalancer.market;

import java.util.List;

import com.rebalancer.common.DemoReset;
import com.rebalancer.instrument.InstrumentCatalog;
import com.rebalancer.instrument.PricedInstrument;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
class MarketReset {

	private final InstrumentCatalog catalog;

	private final MarketSimulation simulation;

	MarketReset(InstrumentCatalog catalog, MarketSimulation simulation) {
		this.catalog = catalog;
		this.simulation = simulation;
	}

	@EventListener
	@Order(DemoReset.MARKET)
	void reset(DemoReset event) {
		// Read now, before an old price tick can overwrite them, but used only if the reset succeeds
		List<PricedInstrument> start = catalog.findAllPriced();
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				simulation.restart(start);
			}
		});
	}

}
