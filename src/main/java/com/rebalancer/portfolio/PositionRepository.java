package com.rebalancer.portfolio;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface PositionRepository extends JpaRepository<Position, UUID> {

	List<Position> findByPortfolioId(UUID portfolioId);

	List<Position> findByPortfolioIdIn(Collection<UUID> portfolioIds);

	Optional<Position> findByPortfolioIdAndInstrumentId(UUID portfolioId, UUID instrumentId);

}
