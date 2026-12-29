package com.rebalancer.ratelimit;

import com.rebalancer.common.ApiException;
import org.springframework.http.HttpStatus;

class UnblockRefusedException extends ApiException {

	UnblockRefusedException(String detail) {
		super(HttpStatus.CONFLICT, "Cannot unblock", detail);
	}

}
