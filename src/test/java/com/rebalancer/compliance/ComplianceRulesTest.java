package com.rebalancer.compliance;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class ComplianceRulesTest {

	private static final BigDecimal TOTAL = new BigDecimal("1000");

	private final IssuerLimitRule issuerLimit = new IssuerLimitRule();

	private final RestrictedListRule restrictedList = new RestrictedListRule(() -> Set.of("BAD"));

	@Test
	void allowsExactlyTenPercentInOneIssuer() {
		assertThat(issuerLimit.check(portfolio(holding("AAA", UUID.randomUUID(), false, "100"))).passed()).isTrue();
	}

	@Test
	void blocksMoreThanTenPercentInOneIssuer() {
		RuleCheck check = issuerLimit.check(portfolio(holding("AAA", UUID.randomUUID(), false, "100.01")));

		assertThat(check.passed()).isFalse();
		assertThat(check.detail()).contains("AAA");
	}

	@Test
	void addsUpHoldingsFromTheSameIssuer() {
		UUID issuer = UUID.randomUUID();

		assertThat(issuerLimit.check(portfolio(
				holding("AAA", issuer, false, "60"),
				holding("AAB", issuer, false, "60"))).passed()).isFalse();
	}

	@Test
	void ignoresExemptInstruments() {
		assertThat(issuerLimit.check(portfolio(holding("TSYF", UUID.randomUUID(), true, "620"))).passed()).isTrue();
	}

	@Test
	void namesOnlyTheHoldingsThatCount() {
		RuleCheck check = issuerLimit.check(portfolio(
				holding("TSYF", UUID.randomUUID(), true, "620"), holding("AAA", UUID.randomUUID(), false, "200")));

		assertThat(check.detail()).contains("AAA").doesNotContain("TSYF");
	}

	@Test
	void blocksTradingARestrictedTicker() {
		RuleCheck check = restrictedList.check(new ProposedPortfolio(TOTAL, List.of(), List.of("AAA", "BAD")));

		assertThat(check.passed()).isFalse();
		assertThat(check.detail()).contains("BAD").doesNotContain("AAA");
	}

	@Test
	void allowsTradingOtherTickers() {
		assertThat(restrictedList.check(new ProposedPortfolio(TOTAL, List.of(), List.of("AAA"))).passed()).isTrue();
	}

	private static ProposedPortfolio portfolio(ProposedPortfolio.Holding... holdings) {
		return new ProposedPortfolio(TOTAL, List.of(holdings), List.of());
	}

	private static ProposedPortfolio.Holding holding(String ticker, UUID issuer, boolean exempt, String value) {
		return new ProposedPortfolio.Holding(ticker, issuer, exempt, new BigDecimal(value));
	}

}
