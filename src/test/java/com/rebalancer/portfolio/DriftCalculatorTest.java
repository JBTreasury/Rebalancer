package com.rebalancer.portfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class DriftCalculatorTest {

	private final DriftCalculator calculator = new DriftCalculator();

	@Test
	void driftIsActualWeightMinusTargetWeight() {
		// 12 x 100 = 1,200 of a 10,000 portfolio, so 12% against a 10% target
		DriftReport report = calculator.calculate(
				List.of(holding("AAA", "12", "100"), holding("BBB", "88", "100")),
				amount("0"),
				Map.of("AAA", amount("0.10"), "BBB", amount("0.90")));

		HoldingDrift aaa = driftOf(report, "AAA");
		assertThat(aaa.actualWeight()).isEqualByComparingTo("0.12");
		assertThat(aaa.targetWeight()).isEqualByComparingTo("0.10");
		assertThat(aaa.drift()).isEqualByComparingTo("0.02");
		assertThat(driftOf(report, "BBB").drift()).isEqualByComparingTo("-0.02");
	}

	@Test
	void cashCountsTowardTotalValue() {
		DriftReport report = calculator.calculate(
				List.of(holding("AAA", "75", "10")),
				amount("250"),
				Map.of("AAA", amount("1")));

		assertThat(report.totalValue()).isEqualByComparingTo("1000");
		assertThat(report.cashWeight()).isEqualByComparingTo("0.25");
		assertThat(driftOf(report, "AAA").actualWeight()).isEqualByComparingTo("0.75");
	}

	@Test
	void actualWeightsAndCashAddUpToOneEvenWhenTheyDoNotDivideEvenly() {
		DriftReport report = calculator.calculate(
				List.of(holding("AAA", "1", "100"), holding("BBB", "1", "100")),
				amount("100"),
				Map.of("AAA", amount("0.5"), "BBB", amount("0.5")));

		BigDecimal sum = report.holdings().stream()
				.map(HoldingDrift::actualWeight)
				.reduce(report.cashWeight(), BigDecimal::add);

		assertThat(sum).isCloseTo(BigDecimal.ONE, within(amount("0.00001")));
	}

	@Test
	void modelStockNotOwnedYetIsUnderTarget() {
		DriftReport report = calculator.calculate(
				List.of(holding("AAA", "10", "100")),
				amount("0"),
				Map.of("AAA", amount("0.80"), "NEW", amount("0.20")));

		assertThat(driftOf(report, "NEW").actualWeight()).isEqualByComparingTo("0");
		assertThat(driftOf(report, "NEW").drift()).isEqualByComparingTo("-0.20");
	}

	@Test
	void ownedStockOutsideTheModelIsOverTarget() {
		DriftReport report = calculator.calculate(
				List.of(holding("AAA", "90", "10"), holding("OLD", "10", "10")),
				amount("0"),
				Map.of("AAA", amount("1")));

		assertThat(driftOf(report, "OLD").targetWeight()).isEqualByComparingTo("0");
		assertThat(driftOf(report, "OLD").drift()).isEqualByComparingTo("0.10");
	}

	@Test
	void emptyPortfolioIsFullyUnderTarget() {
		DriftReport report = calculator.calculate(
				List.of(),
				amount("0"),
				Map.of("AAA", amount("0.60"), "BBB", amount("0.40")));

		assertThat(report.totalValue()).isEqualByComparingTo("0");
		assertThat(report.cashWeight()).isEqualByComparingTo("0");
		assertThat(driftOf(report, "AAA").drift()).isEqualByComparingTo("-0.60");
		assertThat(driftOf(report, "BBB").drift()).isEqualByComparingTo("-0.40");
	}

	private static Holding holding(String ticker, String quantity, String price) {
		return new Holding(ticker, amount(quantity), amount(price));
	}

	private static BigDecimal amount(String value) {
		return new BigDecimal(value);
	}

	private static HoldingDrift driftOf(DriftReport report, String ticker) {
		return report.holdings().stream()
				.filter(h -> h.ticker().equals(ticker))
				.findFirst()
				.orElseThrow(() -> new AssertionError("No drift reported for " + ticker));
	}

}
