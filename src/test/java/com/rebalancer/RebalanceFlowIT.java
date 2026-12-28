package com.rebalancer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.awaitility.Awaitility.await;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

import com.rebalancer.portfolio.DriftReport;
import com.rebalancer.portfolio.DriftService;
import com.rebalancer.rebalance.ProposalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** The whole story: propose, approve, orders to the broker, fills back, weights on target. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class RebalanceFlowIT {

	@Autowired
	private ProposalService proposals;

	@Autowired
	private DriftService driftService;

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void anApprovedProposalBringsThePortfolioBackToItsTargets() {
		TestPortfolios portfolios = new TestPortfolios(jdbc);
		UUID portfolioId = portfolios.create("20000");
		portfolios.hold(portfolioId, "TSYF", "9000");
		portfolios.target(portfolioId, "TSYF", "0.60");
		portfolios.target(portfolioId, "GLDF", "0.09");
		portfolios.target(portfolioId, "TECA", "0.08");
		portfolios.target(portfolioId, "STAA", "0.08");

		proposals.approve(proposals.propose(portfolioId).id());

		await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
			assertThat(jdbc.queryForList("select status from orders where portfolio_id = ?", String.class, portfolioId))
					.hasSize(4).containsOnly("FILLED");
			DriftReport report = driftService.driftFor(portfolioId);
			assertThat(report.holdings()).hasSize(4).allSatisfy(holding ->
					assertThat(holding.drift()).isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005"))));
			assertThat(report.cashWeight()).isGreaterThan(new BigDecimal("0.01"));
		});
	}

}
