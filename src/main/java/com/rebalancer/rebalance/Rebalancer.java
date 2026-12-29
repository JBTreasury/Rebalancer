package com.rebalancer.rebalance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rebalancer.common.Side;
import com.rebalancer.portfolio.PortfolioSnapshot;
import org.springframework.stereotype.Component;

/** Works out the trades that bring a portfolio back to its targets. Pure calculation, no database. */
@Component
class Rebalancer {

	/** Do nothing until some holding is this far from its target. Trading on every wobble costs money. */
	static final BigDecimal TOLERANCE = new BigDecimal("0.02");

	/** Never spend the last 1% of the portfolio: fills can cost a little more than expected. */
	static final BigDecimal CASH_BUFFER = new BigDecimal("0.01");

	static final BigDecimal MINIMUM_TRADE_VALUE = new BigDecimal("5000");

	List<ProposedTrade> propose(PortfolioSnapshot portfolio) {
		BigDecimal totalValue = portfolio.totalValue();
		if (!isOutsideBand(portfolio, totalValue)) {
			return List.of();
		}
		List<ProposedTrade> trades = new ArrayList<>();
		for (PortfolioSnapshot.Line line : portfolio.lines()) {
			BigDecimal shortfall = line.targetWeight().multiply(totalValue).subtract(line.marketValue());
			// Rounding down to whole lots means we never overshoot the target
			BigDecimal quantity = roundDownToLots(
					shortfall.abs().divide(line.instrument().price(), 4, RoundingMode.DOWN), line);
			ProposedTrade trade = new ProposedTrade(line.instrument().id(), line.instrument().ticker(),
					shortfall.signum() > 0 ? Side.BUY : Side.SELL, quantity, line.instrument().price());
			if (trade.value().compareTo(MINIMUM_TRADE_VALUE) >= 0) {
				trades.add(trade);
			}
		}
		return keepCashBuffer(trades, portfolio, totalValue);
	}

	private static boolean isOutsideBand(PortfolioSnapshot portfolio, BigDecimal totalValue) {
		// Compares dollars rather than weights, which avoids dividing and its rounding
		BigDecimal allowed = TOLERANCE.multiply(totalValue);
		return totalValue.signum() > 0 && portfolio.lines().stream()
				.anyMatch(line -> line.targetWeight().multiply(totalValue).subtract(line.marketValue()).abs()
						.compareTo(allowed) >= 0);
	}

	/** Trims the largest purchases until enough cash is left. */
	private static List<ProposedTrade> keepCashBuffer(List<ProposedTrade> trades, PortfolioSnapshot portfolio,
			BigDecimal totalValue) {
		BigDecimal cashAfter = trades.stream()
				.map(trade -> trade.side() == Side.BUY ? trade.value().negate() : trade.value())
				.reduce(portfolio.cash(), BigDecimal::add);
		BigDecimal missing = CASH_BUFFER.multiply(totalValue).subtract(cashAfter);

		List<ProposedTrade> largestBuysFirst = trades.stream()
				.filter(trade -> trade.side() == Side.BUY)
				.sorted(Comparator.comparing(ProposedTrade::value).reversed())
				.toList();
		List<ProposedTrade> result = new ArrayList<>(trades);
		for (ProposedTrade buy : largestBuysFirst) {
			if (missing.signum() <= 0) {
				break;
			}
			BigDecimal lot = lotSize(portfolio, buy);
			BigDecimal lotsToDrop = missing.divide(lot.multiply(buy.price()), 0, RoundingMode.UP);
			BigDecimal dropped = lotsToDrop.multiply(lot).min(buy.quantity());
			missing = missing.subtract(dropped.multiply(buy.price()));

			BigDecimal remaining = buy.quantity().subtract(dropped);
			if (remaining.signum() == 0) {
				result.remove(buy);
			}
			else {
				result.set(result.indexOf(buy),
						new ProposedTrade(buy.instrumentId(), buy.ticker(), buy.side(), remaining, buy.price()));
			}
		}
		return List.copyOf(result);
	}

	private static BigDecimal roundDownToLots(BigDecimal quantity, PortfolioSnapshot.Line line) {
		BigDecimal lot = BigDecimal.valueOf(line.instrument().lotSize());
		return quantity.divide(lot, 0, RoundingMode.DOWN).multiply(lot);
	}

	private static BigDecimal lotSize(PortfolioSnapshot portfolio, ProposedTrade trade) {
		return portfolio.lines().stream()
				.filter(line -> line.instrument().id().equals(trade.instrumentId()))
				.map(line -> BigDecimal.valueOf(line.instrument().lotSize()))
				.findFirst().orElseThrow();
	}

}
