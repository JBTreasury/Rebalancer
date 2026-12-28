package com.rebalancer.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Every topic, created at startup if missing. The reasons for the keys and partitions are in ADR-002. */
@Configuration
public class KafkaTopics {

	/** Key: ticker. */
	public static final String PRICE_TICKS = "price-ticks";

	/** Key: portfolio id. */
	public static final String ORDERS = "orders";

	/** Key: portfolio id. */
	public static final String FILLS = "fills";

	private static final int PARTITIONS = 2;

	@Bean
	NewTopic priceTicksTopic() {
		return topic(PRICE_TICKS);
	}

	@Bean
	NewTopic ordersTopic() {
		return topic(ORDERS);
	}

	@Bean
	NewTopic fillsTopic() {
		return topic(FILLS);
	}

	private static NewTopic topic(String name) {
		// No replica count, so the broker's own default applies both locally and when hosted
		return TopicBuilder.name(name).partitions(PARTITIONS).build();
	}

}
