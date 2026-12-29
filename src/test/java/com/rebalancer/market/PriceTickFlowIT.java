package com.rebalancer.market;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

import com.rebalancer.TestcontainersConfiguration;
import com.rebalancer.instrument.InstrumentCatalog;
import com.rebalancer.instrument.PricedInstrument;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PriceTickFlowIT {

	@Autowired
	private MarketSimulation simulation;

	@Autowired
	private InstrumentCatalog catalog;

	@Autowired
	private JdbcTemplate jdbc;

	private Map<String, BigDecimal> originalPrices;

	@BeforeEach
	void rememberPrices() {
		originalPrices = storedPrices();
	}

	@AfterEach
	void restorePrices() {
		// Other tests share this database and expect the seeded prices
		originalPrices.forEach((ticker, price) -> jdbc.update("""
				update instrument_price set price = ?
				where instrument_id = (select id from instrument where ticker = ?)
				""", price, ticker));
	}

	@Test
	void aSimulatedTickTravelsThroughKafkaAndUpdatesTheStoredPrices() {
		Map<String, BigDecimal> published = simulation.tick();
		assertThat(published).hasSizeGreaterThanOrEqualTo(102);

		await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
				assertThat(storedPrices()).allSatisfy((ticker, price) ->
						assertThat(price).isEqualByComparingTo(published.get(ticker))));
	}

	private Map<String, BigDecimal> storedPrices() {
		return catalog.findAllPriced().stream()
				.collect(Collectors.toMap(PricedInstrument::ticker, PricedInstrument::price));
	}

}
