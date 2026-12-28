package com.rebalancer.portfolio;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface PositionRepository extends JpaRepository<Position, UUID> {

	List<Position> findByPortfolioId(UUID portfolioId);

}
