package com.rebalancer.market;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

import com.rebalancer.TestcontainersConfiguration;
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
	private JdbcTemplate jdbc;

	@Test
	void aSimulatedTickTravelsThroughKafkaAndUpdatesTheStoredPrices() {
		Map<String, BigDecimal> published = simulation.tick();
		assertThat(published).hasSizeGreaterThanOrEqualTo(102);

		await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
			assertThat(storedPrice("TECA")).isEqualByComparingTo(published.get("TECA"));
			assertThat(storedPrice("TSYF")).isEqualByComparingTo(published.get("TSYF"));
		});
	}

	private BigDecimal storedPrice(String ticker) {
		return jdbc.queryForObject("""
				select p.price from instrument_price p join instrument i on i.id = p.instrument_id where i.ticker = ?
				""", BigDecimal.class, ticker);
	}

}
