package com.rebalancer.rebalance;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.rebalancer.compliance.ComplianceOutcome;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Version;

@Entity
class RebalanceProposal {

	@Id
	private UUID id;

	private UUID portfolioId;

	@Enumerated(EnumType.STRING)
	private ProposalStatus status;

	private Instant createdAt;

	@Version
	private Long version;

	// Rows in their own tables that belong to this proposal and have no life of their own
	@ElementCollection
	@CollectionTable(name = "proposed_trade", joinColumns = @JoinColumn(name = "proposal_id"))
	@OrderBy("ticker")
	private List<ProposedTrade> trades = new ArrayList<>();

	@ElementCollection
	@CollectionTable(name = "compliance_result", joinColumns = @JoinColumn(name = "proposal_id"))
	@OrderBy("rule")
	private List<ComplianceOutcome> compliance = new ArrayList<>();

	protected RebalanceProposal() {
	}

	RebalanceProposal(UUID portfolioId, List<ProposedTrade> trades, List<ComplianceOutcome> compliance) {
		this.id = UUID.randomUUID();
		this.portfolioId = portfolioId;
		this.status = ProposalStatus.PROPOSED;
		this.createdAt = Instant.now();
		this.trades.addAll(trades);
		this.compliance.addAll(compliance);
	}

	/** Every status change goes through here, so a decided proposal can never change again. */
	void moveTo(ProposalStatus newStatus) {
		if (status != ProposalStatus.PROPOSED) {
			throw new ProposalConflictException("Proposal " + id + " is already " + status);
		}
		status = newStatus;
	}

	UUID getId() {
		return id;
	}

	UUID getPortfolioId() {
		return portfolioId;
	}

	ProposalStatus getStatus() {
		return status;
	}

	Instant getCreatedAt() {
		return createdAt;
	}

	List<ProposedTrade> getTrades() {
		return trades;
	}

	List<ComplianceOutcome> getCompliance() {
		return compliance;
	}

}
