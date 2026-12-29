package com.rebalancer.market;

import java.math.BigDecimal;
import java.util.UUID;

import com.rebalancer.instrument.InstrumentCatalog;
import com.rebalancer.instrument.NewInstrument;
import com.rebalancer.portfolio.ModelTargets;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarketEventService {

	static final SimulatedInstrument IPO = new SimulatedInstrument("NOVA", "Technology", new BigDecimal("40"), 0.55, 0.25);

	private static final BigDecimal IPO_TARGET_WEIGHT = new BigDecimal("0.03");

	private final MarketSimulation simulation;

	private final InstrumentCatalog catalog;

	private final ModelTargets modelTargets;

	MarketEventService(MarketSimulation simulation, InstrumentCatalog catalog, ModelTargets modelTargets) {
		this.simulation = simulation;
		this.catalog = catalog;
		this.modelTargets = modelTargets;
	}

	@Transactional
	public void trigger(MarketEvent event) {
		switch (event) {
			case TECH_SELL_OFF -> simulation.techSellOff();
			case RECESSION -> simulation.startRecession();
			case TECH_IPO -> launchIpo();
		}
	}

	private void launchIpo() {
		if (catalog.exists(IPO.ticker())) {
			throw new AlreadyTradingException(IPO.ticker());
		}
		UUID instrumentId = catalog.add(new NewInstrument(IPO.ticker(), "Nova Computing", IPO.sector(), 10, IPO.price(),
				BigDecimal.valueOf(IPO.volatility()), BigDecimal.valueOf(IPO.expectedGrowth())));
		modelTargets.addTarget("Growth", instrumentId, IPO_TARGET_WEIGHT);
		simulation.list(IPO);
	}

}
