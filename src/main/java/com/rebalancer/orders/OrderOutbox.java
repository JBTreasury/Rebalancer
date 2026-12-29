package com.rebalancer.orders;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

import com.rebalancer.messaging.KafkaTopics;
import com.rebalancer.orders.v1.OrderEvent;
import com.rebalancer.orders.v1.OrderSide;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Stores order events next to the orders, in the same transaction. Sending to Kafka directly could fail
 * after the orders were saved, or succeed for orders that were then rolled back.
 */
@Component
class OrderOutbox {

	private final JdbcTemplate jdbc;

	OrderOutbox(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	void add(Order order) {
		OrderEvent event = OrderEvent.newBuilder()
				.setEventId(UUID.randomUUID().toString())
				.setOrderId(order.getId().toString())
				.setPortfolioId(order.getPortfolioId().toString())
				.setTicker(order.getTicker())
				.setSide(OrderSide.valueOf(order.getSide().name()))
				.setQuantity(order.getQuantity().setScale(4)) // Avro decimals need the exact scale
				.setStatus(order.getStatus().name())
				.setOccurredAt(order.getCreatedAt())
				.build();
		try {
			jdbc.update("insert into outbox_event (topic, message_key, payload) values (?, ?, ?)",
					KafkaTopics.ORDERS, event.getPortfolioId(), event.toByteBuffer().array());
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

}
