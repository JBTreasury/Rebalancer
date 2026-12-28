package com.rebalancer.rebalance;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.rebalancer.compliance.ComplianceOutcome;

/** A proposal as the API returns it. */
public record ProposalView(UUID id, UUID portfolioId, ProposalStatus status, Instant createdAt,
		List<ProposedTrade> trades, List<ComplianceOutcome> compliance, boolean approvable) {
}
