package com.rebalancer.portfolio;

import com.rebalancer.common.Side;
import com.rebalancer.instrument.InstrumentCatalog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** One fill, one transaction: the processed marker, the position and the cash change together or not at all. */
@Component
class PortfolioFillTransaction {

	private final JdbcTemplate jdbc;

	private final InstrumentCatalog catalog;

	private final PositionRepository positions;

	private final CashBalanceRepository cashBalances;

	PortfolioFillTransaction(JdbcTemplate jdbc, InstrumentCatalog catalog, PositionRepository positions,
			CashBalanceRepository cashBalances) {
		this.jdbc = jdbc;
		this.catalog = catalog;
		this.positions = positions;
		this.cashBalances = cashBalances;
	}

	@Transactional
	public void apply(PortfolioFill fill) {
		int inserted = jdbc.update(
				"insert into portfolio_processed_fill (exec_id) values (?) on conflict (exec_id) do nothing", fill.execId());
		if (inserted == 0) {
			return; // Kafka delivered this fill before
		}

		var instrumentId = catalog.findByTicker(fill.ticker()).id();
		Position position = positions.findByPortfolioIdAndInstrumentId(fill.portfolioId(), instrumentId)
				.orElseGet(() -> new Position(fill.portfolioId(), instrumentId));
		CashBalance cash = cashBalances.findById(fill.portfolioId()).orElseThrow();
		if (fill.side() == Side.BUY) {
			position.buy(fill.quantity(), fill.price());
			cash.add(fill.value().negate());
		}
		else {
			position.sell(fill.quantity());
			cash.add(fill.value());
		}
		positions.save(position);
	}

}
