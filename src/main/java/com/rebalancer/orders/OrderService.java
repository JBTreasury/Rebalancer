package com.rebalancer.orders;

import java.util.Comparator;
import java.util.List;

import com.rebalancer.common.Side;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

	private final OrderRepository orders;

	private final OrderOutbox outbox;

	OrderService(OrderRepository orders, OrderOutbox outbox) {
		this.orders = orders;
		this.outbox = outbox;
	}

	// MANDATORY: must join the caller's transaction, so the approval and its orders are saved together
	@Transactional(propagation = Propagation.MANDATORY)
	public List<OrderView> create(List<NewOrder> newOrders) {
		// Sells go first, because their proceeds pay for the purchases
		List<Order> created = orders.saveAll(newOrders.stream()
				.sorted(Comparator.comparing((NewOrder order) -> order.side() == Side.SELL ? 0 : 1)
						.thenComparing(NewOrder::ticker))
				.map(Order::new)
				.toList());
		created.forEach(outbox::add);
		return created.stream().map(Order::toView).toList();
	}

}
