package com.rebalancer.orders;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.rebalancer.orders.v1.OrderEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sends stored events to Kafka. If the app stops after sending but before marking them, they are sent
 * again, so consumers must ignore repeats. That is "at least once" delivery.
 */
@Component
class OutboxPublisher {

	private static final int BATCH_SIZE = 100;

	private final JdbcTemplate jdbc;

	private final KafkaTemplate<String, Object> kafka;

	OutboxPublisher(JdbcTemplate jdbc, KafkaTemplate<String, Object> kafka) {
		this.jdbc = jdbc;
		this.kafka = kafka;
	}

	@Scheduled(fixedDelay = 500)
	@Transactional
	void publishPending() throws Exception {
		// The row lock stops two app instances from sending the same events at the same time
		List<Pending> batch = jdbc.query("""
				select id, topic, message_key, payload from outbox_event
				where published_at is null order by id limit ? for update
				""",
				(row, number) -> new Pending(row.getLong("id"), row.getString("topic"), row.getString("message_key"),
						row.getBytes("payload")),
				BATCH_SIZE);
		for (Pending event : batch) {
			// Waits for Kafka to confirm each one, which also keeps them in order
			kafka.send(event.topic(), event.key(), OrderEvent.fromByteBuffer(ByteBuffer.wrap(event.payload())))
					.get(10, TimeUnit.SECONDS);
			jdbc.update("update outbox_event set published_at = now() where id = ?", event.id());
		}
	}

	private record Pending(long id, String topic, String key, byte[] payload) {
	}

}
