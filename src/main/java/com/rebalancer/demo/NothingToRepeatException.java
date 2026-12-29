package com.rebalancer.demo;

import com.rebalancer.common.ApiException;
import org.springframework.http.HttpStatus;

class NothingToRepeatException extends ApiException {

	NothingToRepeatException() {
		super(HttpStatus.CONFLICT, "Nothing to repeat yet", "Approve a proposal and wait for its first fill, then try again");
	}

}
