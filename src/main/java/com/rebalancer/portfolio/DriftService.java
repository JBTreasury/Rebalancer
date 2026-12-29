package com.rebalancer.portfolio;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

@Service
public class DriftService {

	private final PortfolioSnapshots snapshots;

	private final DriftCalculator calculator;

	DriftService(PortfolioSnapshots snapshots, DriftCalculator calculator) {
		this.snapshots = snapshots;
		this.calculator = calculator;
	}

	public DriftReport driftFor(UUID portfolioId) {
		return driftOf(snapshots.of(portfolioId));
	}

	DriftReport driftOf(PortfolioSnapshot snapshot) {
		List<Holding> holdings = snapshot.lines().stream()
				.map(line -> new Holding(line.instrument().ticker(), line.quantity(), line.instrument().price()))
				.toList();
		Map<String, BigDecimal> targets = snapshot.lines().stream()
				.collect(Collectors.toMap(line -> line.instrument().ticker(), PortfolioSnapshot.Line::targetWeight));
		return calculator.calculate(holdings, snapshot.cash(), targets);
	}

}
