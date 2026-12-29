package com.rebalancer.rebalance;

import com.rebalancer.common.DemoReset;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class ProposalReset {

	private final JdbcTemplate jdbc;

	ProposalReset(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@EventListener
	@Order(DemoReset.RECORDS)
	void reset(DemoReset event) {
		jdbc.update("delete from proposed_trade");
		jdbc.update("delete from compliance_result");
		jdbc.update("delete from rebalance_proposal");
	}

}
