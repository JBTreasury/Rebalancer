package com.rebalancer.portfolio;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface PortfolioRepository extends JpaRepository<Portfolio, UUID> {

}
