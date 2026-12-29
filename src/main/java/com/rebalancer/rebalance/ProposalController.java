package com.rebalancer.rebalance;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class ProposalController {

	private final ProposalService proposals;

	private final ProposalApprovals approvals;

	ProposalController(ProposalService proposals, ProposalApprovals approvals) {
		this.proposals = proposals;
		this.approvals = approvals;
	}

	// Safe to repeat without an idempotency key: a new proposal replaces the open one and trades nothing
	@PostMapping("/portfolios/{portfolioId}/rebalance-proposals")
	@ResponseStatus(HttpStatus.CREATED)
	ProposalView propose(@PathVariable UUID portfolioId) {
		return proposals.propose(portfolioId);
	}

	@PostMapping("/rebalance-proposals/{proposalId}/approve")
	ApprovalView approve(@PathVariable UUID proposalId, @RequestHeader("Idempotency-Key") String key,
			@Valid @RequestBody ApproveRequest request) {
		return approvals.approve(key, proposalId, request.comment());
	}

	@PostMapping("/rebalance-proposals/{proposalId}/reject")
	ProposalView reject(@PathVariable UUID proposalId) {
		return proposals.reject(proposalId);
	}

	record ApproveRequest(@Size(max = 500) String comment) {
	}

}
