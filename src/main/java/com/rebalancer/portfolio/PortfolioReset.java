package com.rebalancer.portfolio;

import com.rebalancer.common.DemoReset;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class PortfolioReset {

	private final JdbcTemplate jdbc;

	PortfolioReset(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@EventListener
	@Order(DemoReset.PORTFOLIOS)
	void reset(DemoReset event) {
		for (String table : new String[] { "position", "cash_balance", "model_weight" }) {
			String owner = table.equals("model_weight") ? "model_id" : "portfolio_id";
			String start = table.equals("cash_balance") ? "demo_start_cash" : "demo_start_" + table;
			jdbc.update("delete from %s where %s in (select %s from %s)".formatted(table, owner, owner, start));
			jdbc.update("insert into %s select * from %s".formatted(table, start));
		}
		// Recent fill ids stay, so a fill still being repeated is not applied to the restored positions
		jdbc.update("delete from portfolio_processed_fill where processed_at < now() - interval '1 day'");
	}

}
