package com.rebalancer.portfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import com.rebalancer.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PortfolioRepositoryIT {

	@Autowired
	private PortfolioRepository portfolios;

	@Autowired
	private PositionRepository positions;

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void migrationsLoadTheDemoPortfoliosAndInstruments() {
		assertThat(portfolios.findAll()).extracting(Portfolio::getName)
				.contains("Growth", "Balanced", "Defensive");
		assertThat(jdbc.queryForObject("select count(*) from instrument", Long.class)).isEqualTo(102);
	}

	@Test
	void everyModelLeavesTwoPercentForCash() {
		List<BigDecimal> totals = jdbc.queryForList(
				"""
				select sum(w.target_weight) from model_weight w join model m on m.id = w.model_id
				where m.name in ('Growth', 'Balanced', 'Defensive') group by m.id
				""", BigDecimal.class);

		assertThat(totals).hasSize(3).allSatisfy(total -> assertThat(total).isEqualByComparingTo("0.98"));
	}

	@Test
	void noModelTargetsTenPercentOrMoreUnlessExempt() {
		// Such a model could never get a proposal approved (ADR-003)
		assertThat(jdbc.queryForList("""
				select i.ticker from model_weight w join instrument i on i.id = w.instrument_id
				join model m on m.id = w.model_id
				where m.name in ('Growth', 'Balanced', 'Defensive')
				and w.target_weight >= 0.10 and not i.issuer_limit_exempt
				""", String.class)).isEmpty();
	}

	@Test
	void allowsOnlyOnePositionPerPortfolioAndInstrument() {
		Portfolio portfolio = demoPortfolio();
		Position existing = positions.findByPortfolioId(portfolio.getId()).getFirst();
		Position duplicate = new Position(portfolio.getId(), existing.getInstrumentId(), BigDecimal.TEN, BigDecimal.ONE);

		assertThatThrownBy(() -> positions.saveAndFlush(duplicate))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("uq_position_portfolio_instrument");
	}

	// Other tests leave their own portfolios behind, so look for a seeded one by name
	private Portfolio demoPortfolio() {
		return portfolios.findAll().stream()
				.filter(portfolio -> portfolio.getName().equals("Growth"))
				.findFirst().orElseThrow();
	}

}
