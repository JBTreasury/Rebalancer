package com.rebalancer.demo;

import com.rebalancer.common.ApiException;
import org.springframework.http.HttpStatus;

class AdminKeyException extends ApiException {

	AdminKeyException() {
		super(HttpStatus.FORBIDDEN, "Not allowed", "Resetting the demo needs the admin key");
	}

}
