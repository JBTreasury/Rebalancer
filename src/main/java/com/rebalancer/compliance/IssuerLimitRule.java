package com.rebalancer.compliance;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

/** No more than 10% of a portfolio in one issuer. Exempt instruments, such as the Treasury fund, do not count. */
@Component
class IssuerLimitRule implements ComplianceRule {

	private static final BigDecimal LIMIT = new BigDecimal("0.10");

	@Override
	public String name() {
		return "Issuer limit";
	}

	@Override
	public RuleCheck check(ProposedPortfolio portfolio) {
		BigDecimal maximum = LIMIT.multiply(portfolio.totalValue());
		Map<UUID, BigDecimal> valueByIssuer = portfolio.holdings().stream()
				.filter(holding -> !holding.issuerLimitExempt())
				.collect(Collectors.groupingBy(ProposedPortfolio.Holding::issuerId,
						Collectors.reducing(BigDecimal.ZERO, ProposedPortfolio.Holding::marketValue, BigDecimal::add)));

		String overLimit = portfolio.holdings().stream()
				.filter(holding -> !holding.issuerLimitExempt())
				.filter(holding -> valueByIssuer.get(holding.issuerId()).compareTo(maximum) > 0)
				.map(ProposedPortfolio.Holding::ticker)
				.sorted()
				.collect(Collectors.joining(", "));
		return overLimit.isEmpty()
				? RuleCheck.pass("No issuer is above 10%")
				: RuleCheck.fail("More than 10% in one issuer: " + overLimit);
	}

}
