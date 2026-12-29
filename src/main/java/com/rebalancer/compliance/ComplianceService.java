package com.rebalancer.compliance;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ComplianceService {

	private static final Logger log = LoggerFactory.getLogger(ComplianceService.class);

	private final List<ComplianceRule> rules;

	// Spring passes in every ComplianceRule bean it finds
	ComplianceService(List<ComplianceRule> rules) {
		this.rules = rules;
	}

	public List<ComplianceOutcome> check(ProposedPortfolio portfolio) {
		return rules.stream().map(rule -> run(rule, portfolio)).toList();
	}

	/** True only if every active rule has a recorded pass. A missing result blocks, like a failure (ADR-003). */
	public boolean allPassed(List<ComplianceOutcome> outcomes) {
		return rules.stream().allMatch(rule -> outcomes.stream().anyMatch(outcome ->
				outcome.rule().equals(rule.name()) && outcome.status() == ComplianceOutcome.Status.PASSED));
	}

	private static ComplianceOutcome run(ComplianceRule rule, ProposedPortfolio portfolio) {
		try {
			RuleCheck check = rule.check(portfolio);
			return new ComplianceOutcome(rule.name(),
					check.passed() ? ComplianceOutcome.Status.PASSED : ComplianceOutcome.Status.FAILED, check.detail());
		}
		catch (RuntimeException exception) {
			log.error("Compliance rule '{}' could not run", rule.name(), exception);
			return new ComplianceOutcome(rule.name(), ComplianceOutcome.Status.NOT_CHECKED,
					"This rule could not be checked");
		}
	}

}
