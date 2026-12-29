package com.rebalancer.idempotency;

import com.rebalancer.common.ApiException;
import org.springframework.http.HttpStatus;

class IdempotencyKeyReusedException extends ApiException {

	IdempotencyKeyReusedException(String key) {
		super(HttpStatus.UNPROCESSABLE_CONTENT, "Idempotency key already used",
				"Key " + key + " was already used for a different request");
	}

}
