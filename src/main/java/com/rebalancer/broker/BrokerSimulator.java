package com.rebalancer.broker;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.rebalancer.common.Side;
import com.rebalancer.fills.v1.FillEvent;
import com.rebalancer.fills.v1.FillSide;
import com.rebalancer.instrument.InstrumentCatalog;
import com.rebalancer.instrument.PricedInstrument;
import com.rebalancer.messaging.KafkaTopics;
import com.rebalancer.orders.v1.OrderEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Stands in for a real broker: receives orders from Kafka and sends fills back. */
@Component
class BrokerSimulator {

	private final InstrumentCatalog catalog;

	private final FillPlanner planner;

	private final KafkaTemplate<String, Object> kafka;

	private final Duration fillDelay;

	BrokerSimulator(InstrumentCatalog catalog, FillPlanner planner, KafkaTemplate<String, Object> kafka,
			@Value("${broker.fill-delay}") Duration fillDelay) {
		this.catalog = catalog;
		this.planner = planner;
		this.kafka = kafka;
		this.fillDelay = fillDelay;
	}

	// Finishes one order before starting the next, so sells are complete before the purchases they pay for
	@KafkaListener(id = "broker-simulator", topics = KafkaTopics.ORDERS)
	void onOrder(OrderEvent order) throws Exception {
		PricedInstrument instrument = catalog.findByTicker(order.getTicker());
		Side side = Side.valueOf(order.getSide().name());
		for (PlannedFill fill : planner.plan(UUID.fromString(order.getOrderId()), side, order.getQuantity(),
				instrument.lotSize(), instrument.price())) {
			Thread.sleep(fillDelay); // slow enough to watch partial fills arrive
			FillEvent event = FillEvent.newBuilder()
					.setExecId(fill.execId())
					.setOrderId(order.getOrderId())
					.setPortfolioId(order.getPortfolioId())
					.setTicker(order.getTicker())
					.setSide(FillSide.valueOf(side.name()))
					.setQuantity(fill.quantity().setScale(4))
					.setPrice(fill.price())
					.setOccurredAt(Instant.now().truncatedTo(ChronoUnit.MILLIS))
					.build();
			kafka.send(KafkaTopics.FILLS, order.getPortfolioId(), event).get(10, TimeUnit.SECONDS);
		}
	}

}
