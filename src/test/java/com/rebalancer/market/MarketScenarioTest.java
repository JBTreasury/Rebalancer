package com.rebalancer.market;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import org.junit.jupiter.api.Test;

class MarketScenarioTest {

	@Test
	void techSellOffDropsOnlyTechnologyByEightPercent() {
		PriceSimulator simulator = new PriceSimulator(42, market());

		simulator.techSellOff();

		assertThat(simulator.price("TEC0")).isEqualByComparingTo("92");
		assertThat(simulator.price("STA0")).isEqualByComparingTo("100");
		assertThat(simulator.price("GLDF")).isEqualByComparingTo("100");
	}

	@Test
	void recessionDropsStocksAndLiftsGoldAndTreasuries() {
		PriceSimulator simulator = new PriceSimulator(42, market());

		simulator.startRecession();
		IntStream.range(0, PriceSimulator.RECESSION_TICKS).forEach(i -> simulator.tick(1));

		double averageStock = IntStream.range(0, 25)
				.mapToDouble(i -> simulator.price("TEC" + i).add(simulator.price("STA" + i)).doubleValue() / 2)
				.average().orElseThrow();
		assertThat(averageStock).isBetween(70.0, 75.0);
		assertThat(simulator.price("GLDF").doubleValue()).isGreaterThan(103);
		assertThat(simulator.price("TSYF").doubleValue()).isGreaterThan(102);
		assertThat(simulator.recessionActive()).isFalse();
	}

	@Test
	void ipoAddsAStockThatStartsTrading() {
		PriceSimulator simulator = new PriceSimulator(42, market());

		simulator.list(MarketEventService.IPO);

		assertThat(simulator.tick(1)).containsKey("NOVA");
	}

	@Test
	void ipoStockIsExpectedToGrowMoreThanFifteenPercentAYear() {
		// One year is noisy, so average many simulated years
		double averageYearEnd = LongStream.range(0, 2_000)
				.mapToDouble(seed -> {
					PriceSimulator simulator = new PriceSimulator(seed, List.of(MarketEventService.IPO));
					IntStream.range(0, 252).forEach(day -> simulator.tick(390));
					return simulator.price("NOVA").doubleValue();
				})
				.average().orElseThrow();

		double startingPrice = MarketEventService.IPO.price().doubleValue();
		assertThat(averageYearEnd / startingPrice).isCloseTo(Math.exp(MarketEventService.IPO.expectedGrowth()), within(0.05))
				.isGreaterThan(1.15);
	}

	private static List<SimulatedInstrument> market() {
		List<SimulatedInstrument> instruments = new ArrayList<>();
		BigDecimal price = new BigDecimal("100");
		IntStream.range(0, 25).forEach(i -> {
			instruments.add(new SimulatedInstrument("TEC" + i, "Technology", price, 0.40, 0));
			instruments.add(new SimulatedInstrument("STA" + i, "Staples", price, 0.14, 0));
		});
		instruments.add(new SimulatedInstrument("GLDF", "Gold", price, 0.15, 0));
		instruments.add(new SimulatedInstrument("TSYF", "Treasuries", price, 0.06, 0));
		return instruments;
	}

}
