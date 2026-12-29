package com.rebalancer.review;

import com.rebalancer.common.DemoReset;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class ReviewReset {

	private final JdbcTemplate jdbc;

	private final ReviewCaseAggregator aggregator;

	ReviewReset(JdbcTemplate jdbc, ReviewCaseAggregator aggregator) {
		this.jdbc = jdbc;
		this.aggregator = aggregator;
	}

	@EventListener
	@Order(DemoReset.RECORDS)
	void reset(DemoReset event) {
		aggregator.drain();
		jdbc.update("delete from review_case");
	}

}
