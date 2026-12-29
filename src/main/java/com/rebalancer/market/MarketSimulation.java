package com.rebalancer.market;

import java.math.BigDecimal;
import java.util.Map;

import com.rebalancer.instrument.InstrumentCatalog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** The one running market. Methods are synchronized because the ticker and web requests share it. */
@Service
public class MarketSimulation {

	private final InstrumentCatalog catalog;

	private final PriceTickPublisher publisher;

	private final long seed;

	private final MarketClock clock = new MarketClock();

	private PriceSimulator simulator;

	private int speed = 1;

	MarketSimulation(InstrumentCatalog catalog, PriceTickPublisher publisher,
			@Value("${market.simulator.seed}") long seed) {
		this.catalog = catalog;
		this.publisher = publisher;
		this.seed = seed;
	}

	/** Moves the market forward by one real second. */
	synchronized Map<String, BigDecimal> tick() {
		clock.advance(speed);
		Map<String, BigDecimal> prices = simulator().tick(speed);
		publisher.publish(prices);
		return prices;
	}

	public synchronized MarketTime now() {
		return clock.now();
	}

	public long seed() {
		return seed;
	}

	public synchronized int speed() {
		return speed;
	}

	/** At speed 10, each real second covers ten trading minutes. */
	synchronized void setSpeed(int tradingMinutesPerSecond) {
		this.speed = tradingMinutesPerSecond;
	}

	synchronized void techSellOff() {
		simulator().techSellOff();
	}

	synchronized void startRecession() {
		simulator().startRecession();
	}

	public synchronized boolean recessionActive() {
		return simulator().recessionActive();
	}

	synchronized void list(SimulatedInstrument instrument) {
		simulator().list(instrument);
	}

	// Built on first use, once the database is ready. Continues from the last stored prices.
	private PriceSimulator simulator() {
		if (simulator == null) {
			simulator = new PriceSimulator(seed, catalog.findAllPriced().stream()
					.map(i -> new SimulatedInstrument(i.ticker(), i.sector(), i.price(), i.volatility().doubleValue(),
							i.expectedGrowth().doubleValue()))
					.toList());
		}
		return simulator;
	}

}
