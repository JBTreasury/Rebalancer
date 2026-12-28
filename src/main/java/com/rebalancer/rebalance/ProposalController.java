package com.rebalancer.rebalance;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class ProposalController {

	private final ProposalService proposals;

	ProposalController(ProposalService proposals) {
		this.proposals = proposals;
	}

	// Safe to repeat without an idempotency key: a new proposal replaces the open one and trades nothing
	@PostMapping("/portfolios/{portfolioId}/rebalance-proposals")
	@ResponseStatus(HttpStatus.CREATED)
	ProposalView propose(@PathVariable UUID portfolioId) {
		return proposals.propose(portfolioId);
	}

	@PostMapping("/rebalance-proposals/{proposalId}/reject")
	ProposalView reject(@PathVariable UUID proposalId) {
		return proposals.reject(proposalId);
	}

}
