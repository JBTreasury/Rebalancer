package com.rebalancer.market;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.List;

import com.rebalancer.instrument.InstrumentCatalog;
import org.junit.jupiter.api.Test;

class MarketSimulationTest {

	private final MarketSimulation simulation = new MarketSimulation(mock(InstrumentCatalog.class),
			mock(PriceTickPublisher.class), mock(MarketClockStore.class), 42);

	@Test
	void startsFastSoVisitorsSeeTheMarketMove() {
		assertThat(simulation.speed()).isEqualTo(10);
	}

	@Test
	void aRestartGoesBackToTheStartingSpeed() {
		simulation.setSpeed(1);

		simulation.restart(List.of());

		assertThat(simulation.speed()).isEqualTo(10);
	}

}
