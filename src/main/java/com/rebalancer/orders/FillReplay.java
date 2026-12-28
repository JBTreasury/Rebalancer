package com.rebalancer.orders;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.rebalancer.fills.v1.FillEvent;
import com.rebalancer.fills.v1.FillSide;
import com.rebalancer.messaging.KafkaTopics;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Sends a fill to Kafka again, as a broker would after losing its connection. Only the demo uses it. */
@Component
public class FillReplay {

	private final JdbcTemplate jdbc;

	private final KafkaTemplate<String, Object> kafka;

	FillReplay(JdbcTemplate jdbc, KafkaTemplate<String, Object> kafka) {
		this.jdbc = jdbc;
		this.kafka = kafka;
	}

	/** Returns false if the portfolio has no fills yet. */
	public boolean resendLatest(UUID portfolioId, int times) throws Exception {
		List<FillEvent> latest = jdbc.query("""
				select f.*, o.ticker, o.side from fill f join orders o on o.id = f.order_id
				where o.portfolio_id = ? order by f.occurred_at desc limit 1
				""", (row, number) -> FillEvent.newBuilder()
						.setExecId(row.getString("exec_id"))
						.setOrderId(row.getString("order_id"))
						.setPortfolioId(portfolioId.toString())
						.setTicker(row.getString("ticker"))
						.setSide(FillSide.valueOf(row.getString("side")))
						.setQuantity(row.getBigDecimal("quantity"))
						.setPrice(row.getBigDecimal("price"))
						.setOccurredAt(row.getTimestamp("occurred_at").toInstant())
						.build(), portfolioId);
		if (latest.isEmpty()) {
			return false;
		}
		for (int i = 0; i < times; i++) {
			kafka.send(KafkaTopics.FILLS, portfolioId.toString(), latest.getFirst()).get(10, TimeUnit.SECONDS);
		}
		return true;
	}

}
