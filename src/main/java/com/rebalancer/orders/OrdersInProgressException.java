package com.rebalancer.orders;

import com.rebalancer.common.ApiException;
import org.springframework.http.HttpStatus;

class OrdersInProgressException extends ApiException {

	OrdersInProgressException() {
		super(HttpStatus.CONFLICT, "Orders in progress", "Orders are still being filled. Try again in a few seconds");
	}

}
