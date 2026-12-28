package com.rebalancer.portfolio;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.rebalancer.instrument.InstrumentCatalog;
import com.rebalancer.instrument.PricedInstrument;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The way to read a whole portfolio, here and from other modules. */
@Service
public class PortfolioSnapshots {

	private final PortfolioRepository portfolios;

	private final PositionRepository positions;

	private final CashBalanceRepository cashBalances;

	private final ModelWeightRepository modelWeights;

	private final InstrumentCatalog catalog;

	PortfolioSnapshots(PortfolioRepository portfolios, PositionRepository positions,
			CashBalanceRepository cashBalances, ModelWeightRepository modelWeights, InstrumentCatalog catalog) {
		this.portfolios = portfolios;
		this.positions = positions;
		this.cashBalances = cashBalances;
		this.modelWeights = modelWeights;
		this.catalog = catalog;
	}

	@Transactional(readOnly = true)
	public PortfolioSnapshot of(UUID portfolioId) {
		Portfolio portfolio = portfolios.findById(portfolioId)
				.orElseThrow(() -> new PortfolioNotFoundException(portfolioId));
		return of(List.of(portfolio)).getFirst();
	}

	/** Loads any number of portfolios with four queries in total, instead of four for each (N+1). */
	List<PortfolioSnapshot> of(List<Portfolio> wanted) {
		List<UUID> portfolioIds = wanted.stream().map(Portfolio::getId).toList();
		List<UUID> modelIds = wanted.stream().map(Portfolio::getModelId).distinct().toList();
		Map<UUID, BigDecimal> cash = cashBalances.findAllById(portfolioIds).stream()
				.collect(Collectors.toMap(CashBalance::getPortfolioId, CashBalance::getAmount));
		Map<UUID, List<Position>> positionsByPortfolio = positions.findByPortfolioIdIn(portfolioIds).stream()
				.collect(Collectors.groupingBy(Position::getPortfolioId));
		Map<UUID, List<ModelWeight>> weightsByModel = modelWeights.findByModelIdIn(modelIds).stream()
				.collect(Collectors.groupingBy(ModelWeight::getModelId));

		Set<UUID> instrumentIds = new HashSet<>();
		positionsByPortfolio.values().forEach(list -> list.forEach(p -> instrumentIds.add(p.getInstrumentId())));
		weightsByModel.values().forEach(list -> list.forEach(w -> instrumentIds.add(w.getInstrumentId())));
		Map<UUID, PricedInstrument> instruments = catalog.findPriced(instrumentIds);

		return wanted.stream()
				.map(portfolio -> new PortfolioSnapshot(portfolio.getId(),
						cash.getOrDefault(portfolio.getId(), BigDecimal.ZERO),
						lines(positionsByPortfolio.getOrDefault(portfolio.getId(), List.of()),
								weightsByModel.getOrDefault(portfolio.getModelId(), List.of()), instruments)))
				.toList();
	}

	private static List<PortfolioSnapshot.Line> lines(List<Position> held, List<ModelWeight> weights,
			Map<UUID, PricedInstrument> instruments) {
		Map<UUID, BigDecimal> quantities = held.stream()
				.collect(Collectors.toMap(Position::getInstrumentId, Position::getQuantity));
		Map<UUID, BigDecimal> targets = weights.stream()
				.collect(Collectors.toMap(ModelWeight::getInstrumentId, ModelWeight::getTargetWeight));

		Set<UUID> ids = new HashSet<>(quantities.keySet());
		ids.addAll(targets.keySet());
		return ids.stream()
				.map(instruments::get)
				.sorted(Comparator.comparing(PricedInstrument::ticker))
				.map(instrument -> new PortfolioSnapshot.Line(instrument,
						quantities.getOrDefault(instrument.id(), BigDecimal.ZERO),
						targets.getOrDefault(instrument.id(), BigDecimal.ZERO)))
				.toList();
	}

}
