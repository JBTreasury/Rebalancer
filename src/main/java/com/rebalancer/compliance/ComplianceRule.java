package com.rebalancer.compliance;

/** One pre-trade rule. Any Spring bean of this type is applied to every proposal. */
interface ComplianceRule {

	String name();

	RuleCheck check(ProposedPortfolio portfolio);

}
