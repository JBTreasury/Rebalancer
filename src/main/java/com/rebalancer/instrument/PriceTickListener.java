package com.rebalancer.instrument;

import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rebalancer.market.v1.PriceTick;
import com.rebalancer.messaging.KafkaTopics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Stores the latest price of each instrument. */
@Component
class PriceTickListener {

	private final JdbcTemplate jdbc;

	PriceTickListener(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@KafkaListener(id = "instrument-prices", topics = KafkaTopics.PRICE_TICKS, batch = "true")
	@Transactional
	void onPriceTicks(List<ConsumerRecord<String, PriceTick>> records) {
		// Only the newest price matters, so older ticks in the same batch are skipped
		Map<String, PriceTick> latest = new HashMap<>();
		for (ConsumerRecord<String, PriceTick> record : records) {
			// A message that could not be read arrives as null. The next tick replaces it a second later.
			if (record.value() != null) {
				latest.put(record.key(), record.value());
			}
		}
		// Plain SQL batch: about 100 updates a second do not need entities loaded first
		jdbc.batchUpdate("""
				update instrument_price set price = ?, updated_at = ?
				where instrument_id = (select id from instrument where ticker = ?)
				""",
				latest.values().stream()
						.sorted((a, b) -> a.getTicker().compareTo(b.getTicker())) // fixed order avoids deadlocks
						.map(tick -> new Object[] { tick.getPrice(), Timestamp.from(tick.getOccurredAt()), tick.getTicker() })
						.toList());
	}

}
