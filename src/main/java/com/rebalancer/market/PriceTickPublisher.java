package com.rebalancer.market;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import com.rebalancer.market.v1.PriceTick;
import com.rebalancer.messaging.KafkaTopics;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
class PriceTickPublisher {

	private final KafkaTemplate<String, Object> kafka;

	PriceTickPublisher(KafkaTemplate<String, Object> kafka) {
		this.kafka = kafka;
	}

	void publish(Map<String, BigDecimal> prices) {
		Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		// Keyed by ticker, so each ticker's prices stay in order
		prices.forEach((ticker, price) -> kafka.send(KafkaTopics.PRICE_TICKS, ticker, new PriceTick(ticker, price, now)));
	}

}
