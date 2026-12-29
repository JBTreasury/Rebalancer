package com.rebalancer.market;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Moves prices randomly but realistically. Each stock's move mixes three things: the whole market, its
 * sector, and its own news. The same seed always gives the same prices.
 *
 * <p>Prices are calculated as doubles because this invents data. They become exact BigDecimals on the
 * way out, before any money is calculated from them.
 *
 * <p>Not thread-safe: {@link MarketSimulation} guards it.
 */
class PriceSimulator {

	/** At one tick a second, a recession lasts two minutes. */
	static final int RECESSION_TICKS = 120;

	private static final double RECESSION_STOCK_CHANGE = 0.725;

	private static final double RECESSION_GOLD_CHANGE = 1.08;

	private static final double RECESSION_TREASURY_CHANGE = 1.05;

	private static final double TECH_SELL_OFF_CHANGE = 0.92;

	private static final double MINUTES_PER_YEAR = 252.0 * MarketClock.MINUTES_PER_DAY;

	// The three shares of a stock's variance add up to 1, so its volatility stays as configured
	private static final double MARKET_SHARE = Math.sqrt(0.25);

	private static final double SECTOR_SHARE = Math.sqrt(0.25);

	private static final double OWN_SHARE = Math.sqrt(0.50);

	private static final double MINIMUM_PRICE = 0.0001;

	private final Random random;

	// Linked maps keep a fixed order, which the same-seed guarantee depends on
	private final Map<String, SimulatedInstrument> instruments = new LinkedHashMap<>();

	private final Map<String, Double> prices = new LinkedHashMap<>();

	private int recessionTicksLeft;

	PriceSimulator(long seed, Collection<SimulatedInstrument> instruments) {
		this.random = new Random(seed);
		instruments.forEach(this::list);
	}

	/** Starts trading an instrument. */
	final void list(SimulatedInstrument instrument) {
		instruments.put(instrument.ticker(), instrument);
		prices.put(instrument.ticker(), instrument.price().doubleValue());
	}

	/** Moves every price forward by this many trading minutes. */
	Map<String, BigDecimal> tick(int minutes) {
		double years = minutes / MINUTES_PER_YEAR;
		double marketMove = random.nextGaussian();
		Map<String, Double> sectorMoves = new HashMap<>();

		for (SimulatedInstrument instrument : instruments.values()) {
			double sectorMove = sectorMoves.computeIfAbsent(instrument.sector(), sector -> random.nextGaussian());
			double ownMove = random.nextGaussian();
			// Gold and Treasuries do not follow the stock market
			double move = instrument.isStock()
					? MARKET_SHARE * marketMove + SECTOR_SHARE * sectorMove + OWN_SHARE * ownMove
					: ownMove;

			double volatility = instrument.volatility() * volatilityMultiplier();
			// Geometric Brownian motion, the standard simple model for prices
			double change = (instrument.expectedGrowth() - volatility * volatility / 2) * years
					+ volatility * Math.sqrt(years) * move + eventChange(instrument);
			// Multiplying by exp() can never make a price negative
			prices.computeIfPresent(instrument.ticker(),
					(ticker, price) -> Math.max(MINIMUM_PRICE, price * Math.exp(change)));
		}
		if (recessionTicksLeft > 0) {
			recessionTicksLeft--;
		}

		Map<String, BigDecimal> rounded = new LinkedHashMap<>();
		prices.keySet().forEach(ticker -> rounded.put(ticker, price(ticker)));
		return rounded;
	}

	BigDecimal price(String ticker) {
		return BigDecimal.valueOf(prices.get(ticker)).setScale(4, RoundingMode.HALF_UP);
	}

	void techSellOff() {
		instruments.values().stream()
				.filter(instrument -> instrument.sector().equals("Technology"))
				.forEach(instrument -> prices.computeIfPresent(instrument.ticker(),
						(ticker, price) -> price * TECH_SELL_OFF_CHANGE));
	}

	void startRecession() {
		recessionTicksLeft = RECESSION_TICKS;
	}

	boolean recessionActive() {
		return recessionTicksLeft > 0;
	}

	private double volatilityMultiplier() {
		return recessionActive() ? 2 : 1;
	}

	private double eventChange(SimulatedInstrument instrument) {
		if (!recessionActive()) {
			return 0;
		}
		double totalChange = instrument.isGold() ? RECESSION_GOLD_CHANGE
				: instrument.isTreasury() ? RECESSION_TREASURY_CHANGE : RECESSION_STOCK_CHANGE;
		return Math.log(totalChange) / RECESSION_TICKS;
	}

}
