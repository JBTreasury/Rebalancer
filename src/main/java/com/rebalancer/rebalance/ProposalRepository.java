package com.rebalancer.rebalance;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface ProposalRepository extends JpaRepository<RebalanceProposal, UUID> {

	Optional<RebalanceProposal> findByPortfolioIdAndStatus(UUID portfolioId, ProposalStatus status);

	List<RebalanceProposal> findByPortfolioIdInAndStatus(Collection<UUID> portfolioIds, ProposalStatus status);

	Optional<RebalanceProposal> findFirstByPortfolioIdAndStatusOrderByCreatedAtDesc(UUID portfolioId,
			ProposalStatus status);

}
