package com.rebalancer.orders;

import com.rebalancer.common.DemoReset;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class OrderReset {

	private final JdbcTemplate jdbc;

	OrderReset(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@EventListener
	@org.springframework.core.annotation.Order(DemoReset.RECORDS)
	void reset(DemoReset event) {
		// A fill that arrives after the reset would change the restored positions. Orders older than two
		// minutes are stuck, not filling, so they do not block a reset forever.
		Boolean busy = jdbc.queryForObject("""
				select exists (select 1 from orders where status <> 'FILLED' and created_at > now() - interval '2 minutes')
					or exists (select 1 from fill where occurred_at > now() - interval '5 seconds')
				""", Boolean.class);
		if (Boolean.TRUE.equals(busy)) {
			throw new OrdersInProgressException();
		}
		jdbc.update("delete from fill");
		jdbc.update("delete from orders");
		jdbc.update("delete from outbox_event");
	}

}
