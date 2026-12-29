package com.rebalancer.market;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.rebalancer.TestcontainersConfiguration;
import com.rebalancer.instrument.InstrumentCatalog;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class MarketClockStoreIT {

	@Autowired
	private InstrumentCatalog catalog;

	@Autowired
	private MarketClockStore store;

	@Test
	void theClockContinuesAfterTheAppRestarts() {
		MarketSimulation beforeRestart = newSimulation();
		for (int i = 0; i < 50; i++) {
			beforeRestart.tick();
		}

		MarketSimulation afterRestart = newSimulation();

		assertThat(afterRestart.now()).isEqualTo(beforeRestart.now());
		afterRestart.tick();
		assertThat(afterRestart.now()).isNotEqualTo(beforeRestart.now());
	}

	// A second object stands in for a restarted app: it shares only the database
	private MarketSimulation newSimulation() {
		return new MarketSimulation(catalog, mock(PriceTickPublisher.class), store, 42);
	}

}
