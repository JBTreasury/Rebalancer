package com.rebalancer.rebalance;

import java.util.UUID;

import com.rebalancer.common.ApiException;
import org.springframework.http.HttpStatus;

class ProposalNotFoundException extends ApiException {

	ProposalNotFoundException(UUID proposalId) {
		super(HttpStatus.NOT_FOUND, "Proposal not found", "No proposal with id " + proposalId);
	}

}
