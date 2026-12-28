package com.rebalancer.portfolio;

import java.util.UUID;

import com.rebalancer.common.Side;
import com.rebalancer.fills.v1.FillEvent;
import com.rebalancer.messaging.InvalidEventException;
import com.rebalancer.messaging.KafkaTopics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Reads the same topic as the orders module, with its own consumer group, so each gets every fill. */
@Component
class PortfolioFillListener {

	private final PortfolioFills fills;

	PortfolioFillListener(PortfolioFills fills) {
		this.fills = fills;
	}

	@KafkaListener(id = "portfolio-fills", topics = KafkaTopics.FILLS)
	void onFill(FillEvent event) {
		if (event.getQuantity().signum() <= 0) {
			throw new InvalidEventException("Fill " + event.getExecId() + " has no positive quantity");
		}
		fills.apply(new PortfolioFill(event.getExecId(), UUID.fromString(event.getPortfolioId()), event.getTicker(),
				Side.valueOf(event.getSide().name()), event.getQuantity(), event.getPrice()));
	}

}
