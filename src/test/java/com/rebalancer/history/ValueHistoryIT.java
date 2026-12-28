package com.rebalancer.history;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import com.rebalancer.TestPortfolios;
import com.rebalancer.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class ValueHistoryIT {

	@Autowired
	private ValueHistory history;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	@Test
	void recordsWhatEachPortfolioIsWorthOldestFirst() {
		TestPortfolios portfolios = new TestPortfolios(jdbc);
		UUID portfolioId = portfolios.create("1000");
		history.record();
		jdbc.update("update cash_balance set amount = 2000 where portfolio_id = ?", portfolioId);
		entityManager.clear(); // this test is one transaction, so JPA would reuse the old amount
		history.record();

		assertThat(history.recent(List.of(portfolioId)).get(portfolioId))
				.extracting(point -> point.value().intValue()).containsExactly(1000, 2000);
	}

	@Test
	void keepsOnlyTheMostRecentPoints() {
		UUID portfolioId = new TestPortfolios(jdbc).create("1000");
		jdbc.update("""
				insert into portfolio_value (portfolio_id, market_day, market_time, value)
				select ?, 1, '10:00', n from generate_series(1, ?) n
				""", portfolioId, ValueHistory.POINTS_KEPT + 50);

		history.trim();

		assertThat(history.recent(List.of(portfolioId)).get(portfolioId)).hasSize(ValueHistory.POINTS_KEPT)
				.last().satisfies(point -> assertThat(point.value()).isEqualByComparingTo(
						String.valueOf(ValueHistory.POINTS_KEPT + 50)));
	}

}
