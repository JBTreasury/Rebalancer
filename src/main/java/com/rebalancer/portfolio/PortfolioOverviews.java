package com.rebalancer.portfolio;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PortfolioOverviews {

	private final PortfolioRepository portfolios;

	private final PortfolioSnapshots snapshots;

	private final DriftService driftService;

	PortfolioOverviews(PortfolioRepository portfolios, PortfolioSnapshots snapshots, DriftService driftService) {
		this.portfolios = portfolios;
		this.snapshots = snapshots;
		this.driftService = driftService;
	}

	@Transactional(readOnly = true)
	public List<PortfolioOverview> all() {
		return overviews(portfolios.findAll());
	}

	@Transactional(readOnly = true)
	public Optional<PortfolioOverview> find(UUID portfolioId) {
		return portfolios.findById(portfolioId).map(portfolio -> overviews(List.of(portfolio)).getFirst());
	}

	private List<PortfolioOverview> overviews(List<Portfolio> found) {
		Map<UUID, PortfolioSnapshot> byId = snapshots.of(found).stream()
				.collect(Collectors.toMap(PortfolioSnapshot::portfolioId, Function.identity()));
		return found.stream()
				.sorted(Comparator.comparing(Portfolio::getName))
				.map(portfolio -> {
					PortfolioSnapshot snapshot = byId.get(portfolio.getId());
					return new PortfolioOverview(portfolio.getName(), snapshot, driftService.driftOf(snapshot));
				})
				.toList();
	}

}
