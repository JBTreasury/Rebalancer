package com.rebalancer.compliance;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

class ComplianceServiceTest {

	private static final ProposedPortfolio PORTFOLIO = new ProposedPortfolio(BigDecimal.ONE, List.of(), List.of());

	@Test
	void reportsTheOutcomeOfEveryRule() {
		ComplianceService service = new ComplianceService(List.of(
				rule("first", RuleCheck.pass("fine")), rule("second", RuleCheck.fail("too much"))));

		assertThat(service.check(PORTFOLIO)).containsExactly(
				new ComplianceOutcome("first", ComplianceOutcome.Status.PASSED, "fine"),
				new ComplianceOutcome("second", ComplianceOutcome.Status.FAILED, "too much"));
	}

	@Test
	void aRuleThatCrashesCountsAsNotCheckedAndTheOthersStillRun() {
		ComplianceService service = new ComplianceService(List.of(
				new ComplianceRule() {
					@Override
					public String name() {
						return "broken";
					}

					@Override
					public RuleCheck check(ProposedPortfolio portfolio) {
						throw new IllegalStateException("no data");
					}
				},
				rule("second", RuleCheck.pass("fine"))));

		assertThat(service.check(PORTFOLIO)).extracting(ComplianceOutcome::status)
				.containsExactly(ComplianceOutcome.Status.NOT_CHECKED, ComplianceOutcome.Status.PASSED);
	}

	@Test
	void approvalNeedsAPassFromEveryActiveRule() {
		ComplianceService service = new ComplianceService(List.of(
				rule("first", RuleCheck.pass("")), rule("second", RuleCheck.pass(""))));
		ComplianceOutcome firstPassed = new ComplianceOutcome("first", ComplianceOutcome.Status.PASSED, "");

		assertThat(service.allPassed(service.check(PORTFOLIO))).isTrue();
		// Fail closed: a missing result blocks approval just like a failed one (ADR-003)
		assertThat(service.allPassed(List.of(firstPassed))).isFalse();
		assertThat(service.allPassed(List.of())).isFalse();
		assertThat(service.allPassed(List.of(firstPassed,
				new ComplianceOutcome("second", ComplianceOutcome.Status.NOT_CHECKED, "")))).isFalse();
		assertThat(service.allPassed(List.of(firstPassed,
				new ComplianceOutcome("second", ComplianceOutcome.Status.FAILED, "")))).isFalse();
	}

	@Test
	void aPassFromAnotherRuleDoesNotCount() {
		ComplianceService service = new ComplianceService(List.of(rule("first", RuleCheck.pass(""))));

		assertThat(service.allPassed(List.of(
				new ComplianceOutcome("something else", ComplianceOutcome.Status.PASSED, "")))).isFalse();
	}

	private static ComplianceRule rule(String name, RuleCheck result) {
		return new ComplianceRule() {
			@Override
			public String name() {
				return name;
			}

			@Override
			public RuleCheck check(ProposedPortfolio portfolio) {
				return result;
			}
		};
	}

}
