package com.rebalancer.history;

import com.rebalancer.common.DemoReset;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class HistoryReset {

	private final JdbcTemplate jdbc;

	HistoryReset(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@EventListener
	@Order(DemoReset.RECORDS)
	void reset(DemoReset event) {
		jdbc.update("delete from portfolio_value");
	}

}
