package com.rebalancer.market;

import com.rebalancer.common.ApiException;
import org.springframework.http.HttpStatus;

class AlreadyTradingException extends ApiException {

	AlreadyTradingException(String ticker) {
		super(HttpStatus.CONFLICT, "Already trading", ticker + " is already trading");
	}

}
