package com.rebalancer.market;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Keeps the simulated time in the database, so it survives a restart. */
@Component
class MarketClockStore {

	private final JdbcTemplate jdbc;

	MarketClockStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	long load() {
		return jdbc.queryForObject("select minutes_elapsed from market_clock", Long.class);
	}

	void save(long minutesElapsed) {
		jdbc.update("update market_clock set minutes_elapsed = ?", minutesElapsed);
	}

}
