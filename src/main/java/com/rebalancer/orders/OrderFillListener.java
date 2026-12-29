package com.rebalancer.orders;

import java.sql.Timestamp;
import java.util.UUID;

import com.rebalancer.fills.v1.FillEvent;
import com.rebalancer.messaging.InvalidEventException;
import com.rebalancer.messaging.KafkaTopics;
import com.rebalancer.review.ReviewSignal;
import com.rebalancer.review.ReviewType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Records each fill and updates how much of its order is done. */
@Component
class OrderFillListener {

	private final OrderRepository orders;

	private final JdbcTemplate jdbc;

	private final ApplicationEventPublisher events;

	OrderFillListener(OrderRepository orders, JdbcTemplate jdbc, ApplicationEventPublisher events) {
		this.orders = orders;
		this.jdbc = jdbc;
		this.events = events;
	}

	@KafkaListener(id = "order-fills", topics = KafkaTopics.FILLS)
	@Transactional
	void onFill(FillEvent event) {
		if (event.getQuantity().signum() <= 0) {
			throw new InvalidEventException("Fill " + event.getExecId() + " has no positive quantity");
		}
		Order order = orders.findById(UUID.fromString(event.getOrderId()))
				.orElseThrow(() -> new InvalidEventException("Fill for unknown order " + event.getOrderId()));

		// The insert and the order update commit together, so a repeat finds the exec_id and stops here
		int inserted = jdbc.update("""
				insert into fill (exec_id, order_id, quantity, price, occurred_at) values (?, ?, ?, ?, ?)
				on conflict (exec_id) do nothing
				""", event.getExecId(), order.getId(), event.getQuantity(), event.getPrice(),
				Timestamp.from(event.getOccurredAt()));
		if (inserted == 1) {
			order.addFill(event.getQuantity());
		}
		else {
			events.publishEvent(new ReviewSignal(ReviewType.DUPLICATE_FILL, event.getExecId(),
					"A fill of " + event.getTicker() + " arrived again and was not applied"));
		}
	}

}
