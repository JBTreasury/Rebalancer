package com.rebalancer.rebalance;

import com.rebalancer.common.ApiException;
import org.springframework.http.HttpStatus;

class ProposalConflictException extends ApiException {

	ProposalConflictException(String detail) {
		super(HttpStatus.CONFLICT, "Not possible right now", detail);
	}

}
