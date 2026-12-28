package com.rebalancer.rebalance;

import java.util.UUID;

import com.rebalancer.idempotency.IdempotentRequests;
import org.springframework.stereotype.Service;

/** Approves a proposal once per idempotency key, however many times the request is sent. */
@Service
public class ProposalApprovals {

	private final ProposalService proposals;

	private final IdempotentRequests idempotentRequests;

	ProposalApprovals(ProposalService proposals, IdempotentRequests idempotentRequests) {
		this.proposals = proposals;
		this.idempotentRequests = idempotentRequests;
	}

	public ApprovalView approve(String key, UUID proposalId, String comment) {
		// The proposal id is part of the request, so reusing a key for another proposal is refused too
		return idempotentRequests.once(key, new Fingerprint(proposalId, comment), ApprovalView.class,
				() -> proposals.approve(proposalId));
	}

	private record Fingerprint(UUID proposalId, String comment) {
	}

}
