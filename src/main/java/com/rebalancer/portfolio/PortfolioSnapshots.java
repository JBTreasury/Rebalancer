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
		BigDecimal cash = cashBalances.findById(portfolioId).map(CashBalance::getAmount).orElse(BigDecimal.ZERO);
		Map<UUID, BigDecimal> quantities = positions.findByPortfolioId(portfolioId).stream()
				.collect(Collectors.toMap(Position::getInstrumentId, Position::getQuantity));
		Map<UUID, BigDecimal> targets = modelWeights.findByModelId(portfolio.getModelId()).stream()
				.collect(Collectors.toMap(ModelWeight::getInstrumentId, ModelWeight::getTargetWeight));

		// Collect every id first and load them together, instead of one query per holding (N+1)
		Set<UUID> ids = new HashSet<>(quantities.keySet());
		ids.addAll(targets.keySet());
		List<PortfolioSnapshot.Line> lines = catalog.findPriced(ids).values().stream()
				.sorted(Comparator.comparing(PricedInstrument::ticker))
				.map(instrument -> new PortfolioSnapshot.Line(instrument,
						quantities.getOrDefault(instrument.id(), BigDecimal.ZERO),
						targets.getOrDefault(instrument.id(), BigDecimal.ZERO)))
				.toList();
		return new PortfolioSnapshot(portfolioId, cash, lines);
	}

}
