package com.rebalancer.instrument;

import com.rebalancer.common.DemoReset;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class InstrumentReset {

	private final JdbcTemplate jdbc;

	InstrumentReset(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@EventListener
	@Order(DemoReset.INSTRUMENTS)
	void reset(DemoReset event) {
		jdbc.update("delete from instrument_price where instrument_id not in (select instrument_id from demo_start_price)");
		jdbc.update("delete from instrument where id not in (select instrument_id from demo_start_price)");
		jdbc.update("""
				update instrument_price p set price = s.price, updated_at = now()
				from demo_start_price s where s.instrument_id = p.instrument_id
				""");
	}

}
