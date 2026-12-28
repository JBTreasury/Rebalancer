package com.rebalancer.portfolio;

import java.math.BigDecimal;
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

@Service
public class DriftService {

	private final PortfolioRepository portfolios;

	private final PositionRepository positions;

	private final CashBalanceRepository cashBalances;

	private final ModelWeightRepository modelWeights;

	private final InstrumentCatalog catalog;

	private final DriftCalculator calculator;

	DriftService(PortfolioRepository portfolios, PositionRepository positions, CashBalanceRepository cashBalances,
			ModelWeightRepository modelWeights, InstrumentCatalog catalog, DriftCalculator calculator) {
		this.portfolios = portfolios;
		this.positions = positions;
		this.cashBalances = cashBalances;
		this.modelWeights = modelWeights;
		this.catalog = catalog;
		this.calculator = calculator;
	}

	@Transactional(readOnly = true)
	public DriftReport driftFor(UUID portfolioId) {
		Portfolio portfolio = portfolios.findById(portfolioId)
				.orElseThrow(() -> new PortfolioNotFoundException(portfolioId));
		List<Position> held = positions.findByPortfolioId(portfolioId);
		List<ModelWeight> weights = modelWeights.findByModelId(portfolio.getModelId());
		BigDecimal cash = cashBalances.findById(portfolioId).map(CashBalance::getAmount).orElse(BigDecimal.ZERO);

		// Collect every id first and load them together, instead of one query per holding (N+1)
		Set<UUID> ids = new HashSet<>();
		held.forEach(position -> ids.add(position.getInstrumentId()));
		weights.forEach(weight -> ids.add(weight.getInstrumentId()));
		Map<UUID, PricedInstrument> instruments = catalog.findPriced(ids);

		List<Holding> holdings = held.stream()
				.map(position -> {
					PricedInstrument instrument = instruments.get(position.getInstrumentId());
					return new Holding(instrument.ticker(), position.getQuantity(), instrument.price());
				})
				.toList();
		Map<String, BigDecimal> targets = weights.stream()
				.collect(Collectors.toMap(weight -> instruments.get(weight.getInstrumentId()).ticker(),
						ModelWeight::getTargetWeight));

		return calculator.calculate(holdings, cash, targets);
	}

}
