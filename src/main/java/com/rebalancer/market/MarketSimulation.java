package com.rebalancer.market;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.rebalancer.instrument.InstrumentCatalog;
import com.rebalancer.instrument.PricedInstrument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** The one running market. Methods are synchronized because the ticker and web requests share it. */
@Service
public class MarketSimulation {

	/** A trading day in 39 seconds. At 1, visitors would wait minutes to see prices move. */
	private static final int STARTING_SPEED = 10;

	private final InstrumentCatalog catalog;

	private final PriceTickPublisher publisher;

	private final long seed;

	private final MarketClockStore clockStore;

	private MarketClock clock;

	private PriceSimulator simulator;

	private int speed = STARTING_SPEED;

	MarketSimulation(InstrumentCatalog catalog, PriceTickPublisher publisher, MarketClockStore clockStore,
			@Value("${market.simulator.seed}") long seed) {
		this.catalog = catalog;
		this.publisher = publisher;
		this.clockStore = clockStore;
		this.seed = seed;
	}

	/** Moves the market forward by one real second. */
	synchronized Map<String, BigDecimal> tick() {
		clock().advance(speed);
		Map<String, BigDecimal> prices = simulator().tick(speed);
		publisher.publish(prices);
		clockStore.save(clock().minutesElapsed());
		return prices;
	}

	public synchronized MarketTime now() {
		return clock().now();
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

	private MarketClock clock() {
		if (clock == null) {
			clock = new MarketClock(clockStore.load());
		}
		return clock;
	}

	// Built on first use, once the database is ready. Continues from the last stored prices.
	private PriceSimulator simulator() {
		if (simulator == null) {
			simulator = startFrom(catalog.findAllPriced());
		}
		return simulator;
	}

	/** Back to the first morning, with the same seed and so the same random moves. */
	synchronized void restart(List<PricedInstrument> instruments) {
		clock = new MarketClock();
		speed = STARTING_SPEED;
		simulator = startFrom(instruments);
	}

	private PriceSimulator startFrom(List<PricedInstrument> instruments) {
		return new PriceSimulator(seed, instruments.stream()
				.map(i -> new SimulatedInstrument(i.ticker(), i.sector(), i.price(), i.volatility().doubleValue(),
						i.expectedGrowth().doubleValue()))
				.toList());
	}

}
