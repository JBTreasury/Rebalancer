package com.rebalancer.rebalance;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import com.rebalancer.common.Side;
import com.rebalancer.instrument.PricedInstrument;
import com.rebalancer.portfolio.PortfolioSnapshot;
import org.junit.jupiter.api.Test;

class RebalancerTest {

	private final Rebalancer rebalancer = new Rebalancer();

	@Test
	void noTradesWhenEveryHoldingIsInsideTheBand() {
		// AAA is 51% against 50%, inside the 2% band
		PortfolioSnapshot portfolio = portfolio("20000",
				line("AAA", "100", "5100", "0.50"),
				line("BBB", "100", "4700", "0.48"));

		assertThat(rebalancer.propose(portfolio)).isEmpty();
	}

	@Test
	void driftOfExactlyTwoPercentTriggersARebalance() {
		PortfolioSnapshot portfolio = portfolio("20000",
				line("AAA", "100", "5200", "0.50"),
				line("BBB", "100", "4600", "0.48"));

		assertThat(rebalancer.propose(portfolio)).isNotEmpty();
	}

	@Test
	void sellsWhatIsOverTargetAndBuysWhatIsUnder() {
		PortfolioSnapshot portfolio = portfolio("20000",
				line("AAA", "100", "6000", "0.50"),
				line("BBB", "100", "3800", "0.48"));

		List<ProposedTrade> trades = rebalancer.propose(portfolio);

		assertThat(trades).extracting(ProposedTrade::ticker, ProposedTrade::side)
				.containsExactlyInAnyOrder(
						org.assertj.core.groups.Tuple.tuple("AAA", Side.SELL),
						org.assertj.core.groups.Tuple.tuple("BBB", Side.BUY));
	}

	@Test
	void weightsEndWithinToleranceAfterTheTrades() {
		PortfolioSnapshot portfolio = portfolio("20000",
				line("AAA", "137", "4380", "0.50"),
				line("BBB", "53", "7170", "0.30"),
				line("CCC", "211", "0", "0.18"));

		List<ProposedTrade> trades = rebalancer.propose(portfolio);

		BigDecimal total = portfolio.totalValue();
		portfolio.lines().forEach(line -> {
			BigDecimal value = quantityAfter(line, trades).multiply(line.instrument().price());
			double weight = value.doubleValue() / total.doubleValue();
			assertThat(Math.abs(weight - line.targetWeight().doubleValue())).isLessThan(0.02);
		});
	}

	@Test
	void quantitiesAreWholeLots() {
		PortfolioSnapshot portfolio = portfolio("20000",
				line("AAA", "137", "6000", "0.50"),
				line("BBB", "53", "3000", "0.48"));

		assertThat(rebalancer.propose(portfolio)).isNotEmpty().allSatisfy(trade ->
				assertThat(trade.quantity().remainder(BigDecimal.TEN)).isEqualByComparingTo("0"));
	}

	@Test
	void keepsTheCashBufferWhenThereIsAlmostNoCash() {
		PortfolioSnapshot portfolio = portfolio("0",
				line("AAA", "997", "600", "0.50"),
				line("BBB", "100", "4000", "0.48"));

		List<ProposedTrade> trades = rebalancer.propose(portfolio);

		BigDecimal buffer = portfolio.totalValue().multiply(Rebalancer.CASH_BUFFER);
		assertThat(trades).isNotEmpty();
		assertThat(cashAfter(portfolio, trades)).isGreaterThanOrEqualTo(buffer);
	}

	@Test
	void shrinksPurchasesInsteadOfUsingTheCashBuffer() {
		// Targets add up to 100%, so without the buffer every dollar would be spent
		PortfolioSnapshot portfolio = portfolio("1000000",
				line("AAA", "100", "0", "0.60"),
				line("BBB", "100", "0", "0.40"));

		List<ProposedTrade> trades = rebalancer.propose(portfolio);

		assertThat(cashAfter(portfolio, trades)).isBetween(new BigDecimal("10000"), new BigDecimal("12000"));
	}

	@Test
	void skipsTradesTooSmallToBeWorthMaking() {
		PortfolioSnapshot portfolio = portfolio("20000",
				line("AAA", "100", "6000", "0.50"),
				line("BBB", "100", "3560", "0.45"),
				line("CCC", "100", "240", "0.03")); // $6,000 short, but only $4,000 for DDD
		PortfolioSnapshot withTiny = new PortfolioSnapshot(portfolio.portfolioId(), portfolio.cash(),
				List.of(portfolio.lines().get(0), portfolio.lines().get(1), line("DDD", "100", "200", "0.024")));

		assertThat(rebalancer.propose(portfolio)).extracting(ProposedTrade::ticker).contains("CCC");
		assertThat(rebalancer.propose(withTiny)).extracting(ProposedTrade::ticker).doesNotContain("DDD");
	}

	@Test
	void sellsEverythingWhenAHoldingIsNoLongerInTheModel() {
		PortfolioSnapshot portfolio = portfolio("20000",
				line("AAA", "100", "9000", "0.98"),
				line("OLD", "100", "800", "0"));

		assertThat(rebalancer.propose(portfolio))
				.filteredOn(trade -> trade.ticker().equals("OLD"))
				.singleElement()
				.satisfies(trade -> {
					assertThat(trade.side()).isEqualTo(Side.SELL);
					assertThat(trade.quantity()).isEqualByComparingTo("800");
				});
	}

	@Test
	void makesATradeWorthExactlyTheMinimum() {
		// BBB is worth $475,000 of $1,000,000 against a 48% target: $5,000 short
		PortfolioSnapshot portfolio = portfolio("20000",
				line("AAA", "100", "5050", "0.45"),
				line("BBB", "100", "4750", "0.48"));

		assertThat(rebalancer.propose(portfolio)).extracting(ProposedTrade::ticker).contains("BBB");
	}

	private static BigDecimal quantityAfter(PortfolioSnapshot.Line line, List<ProposedTrade> trades) {
		return trades.stream()
				.filter(trade -> trade.ticker().equals(line.instrument().ticker()))
				.map(trade -> trade.side() == Side.BUY ? trade.quantity() : trade.quantity().negate())
				.reduce(line.quantity(), BigDecimal::add);
	}

	private static BigDecimal cashAfter(PortfolioSnapshot portfolio, List<ProposedTrade> trades) {
		return trades.stream()
				.map(trade -> trade.side() == Side.BUY ? trade.value().negate() : trade.value())
				.reduce(portfolio.cash(), BigDecimal::add);
	}

	private static PortfolioSnapshot portfolio(String cash, PortfolioSnapshot.Line... lines) {
		return new PortfolioSnapshot(UUID.randomUUID(), new BigDecimal(cash), Arrays.asList(lines));
	}

	private static PortfolioSnapshot.Line line(String ticker, String price, String quantity, String target) {
		PricedInstrument instrument = new PricedInstrument(UUID.randomUUID(), ticker, ticker, UUID.randomUUID(),
				"Technology", 10, false, new BigDecimal(price), BigDecimal.ZERO, BigDecimal.ZERO);
		return new PortfolioSnapshot.Line(instrument, new BigDecimal(quantity), new BigDecimal(target));
	}

}
