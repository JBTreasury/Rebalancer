package com.rebalancer.rebalance;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface ProposalRepository extends JpaRepository<RebalanceProposal, UUID> {

	Optional<RebalanceProposal> findByPortfolioIdAndStatus(UUID portfolioId, ProposalStatus status);

}
