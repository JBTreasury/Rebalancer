package com.rebalancer.market;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class PriceSimulatorTest {

	private static final List<SimulatedInstrument> INSTRUMENTS = List.of(
			instrument("TECA", "Technology", 0.40),
			instrument("TECB", "Technology", 0.40),
			instrument("STAA", "Staples", 0.14),
			instrument("GLDF", "Gold", 0.15));

	@Test
	void sameSeedGivesTheSamePrices() {
		PriceSimulator first = new PriceSimulator(42, INSTRUMENTS);
		PriceSimulator second = new PriceSimulator(42, INSTRUMENTS);

		IntStream.range(0, 100).forEach(i -> assertThat(first.tick(1)).isEqualTo(second.tick(1)));
	}

	@Test
	void differentSeedsGiveDifferentPrices() {
		assertThat(new PriceSimulator(1, INSTRUMENTS).tick(1)).isNotEqualTo(new PriceSimulator(2, INSTRUMENTS).tick(1));
	}

	@Test
	void pricesStayPositive() {
		PriceSimulator simulator = new PriceSimulator(42, List.of(
				new SimulatedInstrument("WILD", "Technology", new BigDecimal("0.01"), 3.0, 0)));

		IntStream.range(0, 5_000).forEach(i -> assertThat(simulator.tick(390).get("WILD")).isPositive());
	}

	@Test
	void stocksInOneSectorMoveTogetherMoreThanStocksInDifferentSectors() {
		PriceSimulator simulator = new PriceSimulator(42, INSTRUMENTS);
		double[] techA = returns(simulator, "TECA", 3_000);
		double[] techB = returns(new PriceSimulator(42, INSTRUMENTS), "TECB", 3_000);
		double[] staples = returns(new PriceSimulator(42, INSTRUMENTS), "STAA", 3_000);

		double sameSector = correlation(techA, techB);
		double otherSector = correlation(techA, staples);

		assertThat(sameSector).isGreaterThan(0.4);
		assertThat(sameSector).isGreaterThan(otherSector + 0.1);
	}

	@Test
	void jumpyStocksMoveMoreThanCalmOnes() {
		double[] jumpy = returns(new PriceSimulator(42, INSTRUMENTS), "TECA", 3_000);
		double[] calm = returns(new PriceSimulator(42, INSTRUMENTS), "STAA", 3_000);

		// 0.40 against 0.14 yearly volatility is about 2.9 times
		assertThat(standardDeviation(jumpy) / standardDeviation(calm)).isBetween(2.5, 3.3);
	}

	private static SimulatedInstrument instrument(String ticker, String sector, double volatility) {
		return new SimulatedInstrument(ticker, sector, new BigDecimal("100"), volatility, 0);
	}

	private static double[] returns(PriceSimulator simulator, String ticker, int ticks) {
		double[] returns = new double[ticks];
		double previous = simulator.price(ticker).doubleValue();
		for (int i = 0; i < ticks; i++) {
			double current = simulator.tick(10).get(ticker).doubleValue();
			returns[i] = Math.log(current / previous);
			previous = current;
		}
		return returns;
	}

	private static double mean(double[] values) {
		return java.util.Arrays.stream(values).average().orElseThrow();
	}

	private static double standardDeviation(double[] values) {
		double mean = mean(values);
		return Math.sqrt(java.util.Arrays.stream(values).map(v -> (v - mean) * (v - mean)).average().orElseThrow());
	}

	private static double correlation(double[] a, double[] b) {
		double meanA = mean(a);
		double meanB = mean(b);
		double covariance = IntStream.range(0, a.length).mapToDouble(i -> (a[i] - meanA) * (b[i] - meanB)).average()
				.orElseThrow();
		return covariance / (standardDeviation(a) * standardDeviation(b));
	}

}
