package com.rebalancer;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

/** Creates portfolios for tests, so tests never change the seeded ones. */
public class TestPortfolios {

	private final JdbcTemplate jdbc;

	public TestPortfolios(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/** A portfolio with its own empty model. */
	public UUID create(String cash) {
		UUID id = UUID.randomUUID();
		jdbc.update("insert into model (id, name) values (?, ?)", id, "Test " + id);
		jdbc.update("insert into portfolio (id, name, model_id) values (?, ?, ?)", id, "Test " + id, id);
		jdbc.update("insert into cash_balance (portfolio_id, amount) values (?, ?)", id, new BigDecimal(cash));
		return id;
	}

	public void hold(UUID portfolioId, String ticker, String quantity) {
		jdbc.update("""
				insert into position (id, portfolio_id, instrument_id, quantity, avg_cost)
				select ?, ?, i.id, ?, p.price from instrument i join instrument_price p on p.instrument_id = i.id
				where i.ticker = ?
				""", UUID.randomUUID(), portfolioId, new BigDecimal(quantity), ticker);
	}

	public void target(UUID portfolioId, String ticker, String weight) {
		jdbc.update("insert into model_weight (model_id, instrument_id, target_weight) select ?, id, ? from instrument where ticker = ?",
				portfolioId, new BigDecimal(weight), ticker);
	}

}
