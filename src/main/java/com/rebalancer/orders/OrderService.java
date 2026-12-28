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

	OrderService(OrderRepository orders) {
		this.orders = orders;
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
		return created.stream().map(Order::toView).toList();
	}

}
