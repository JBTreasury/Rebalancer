package com.rebalancer.rebalance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import com.rebalancer.TestPortfolios;
import com.rebalancer.TestcontainersConfiguration;
import com.rebalancer.common.ApiException;
import com.rebalancer.common.Side;
import com.rebalancer.compliance.ComplianceOutcome;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional // rolls back everything each test creates
class ProposalServiceIT {

	@Autowired
	private ProposalService proposals;

	@Autowired
	private JdbcTemplate jdbc;

	private TestPortfolios portfolios;

	private UUID portfolioId;

	@BeforeEach
	void createPortfolio() {
		portfolios = new TestPortfolios(jdbc);
		portfolioId = portfolios.create("1000000");
	}

	@Test
	void proposesTradesAndStoresThemWithTheirComplianceResults() {
		portfolios.target(portfolioId, "TSYF", "0.50");
		portfolios.target(portfolioId, "TECA", "0.08");

		ProposalView proposal = proposals.propose(portfolioId);

		assertThat(proposal.status()).isEqualTo(ProposalStatus.PROPOSED);
		assertThat(proposal.trades()).extracting(ProposedTrade::ticker).containsExactly("TECA", "TSYF");
		assertThat(proposal.trades()).extracting(ProposedTrade::side).containsOnly(Side.BUY);
		assertThat(proposal.compliance()).hasSize(2)
				.allSatisfy(result -> assertThat(result.status()).isEqualTo(ComplianceOutcome.Status.PASSED));
		assertThat(proposal.approvable()).isTrue();
	}

	@Test
	void aProposalThatBreaksTheIssuerLimitCannotBeApproved() {
		portfolios.target(portfolioId, "TECA", "0.20");

		assertThat(proposals.propose(portfolioId).approvable()).isFalse();
	}

	@Test
	void aProposalThatTradesARestrictedTickerCannotBeApproved() {
		jdbc.update("insert into restricted_ticker (ticker, reason) values ('TECB', 'test')");
		portfolios.target(portfolioId, "TECB", "0.05");

		assertThat(proposals.propose(portfolioId).approvable()).isFalse();
	}

	@Test
	void refusesWhenThePortfolioIsAlreadyInsideTheBand() {
		assertThatThrownBy(() -> proposals.propose(portfolioId)).isInstanceOf(ApiException.class)
				.hasMessageContaining("inside its 2% band");
	}

	@Test
	void aNewProposalReplacesTheOpenOne() {
		portfolios.target(portfolioId, "TSYF", "0.50");
		ProposalView first = proposals.propose(portfolioId);

		ProposalView second = proposals.propose(portfolioId);

		assertThat(proposals.find(first.id()).status()).isEqualTo(ProposalStatus.EXPIRED);
		assertThat(proposals.find(second.id()).status()).isEqualTo(ProposalStatus.PROPOSED);
	}

	@Test
	void aRejectedProposalCannotBeRejectedAgain() {
		portfolios.target(portfolioId, "TSYF", "0.50");
		UUID proposalId = proposals.propose(portfolioId).id();

		assertThat(proposals.reject(proposalId).status()).isEqualTo(ProposalStatus.REJECTED);
		assertThatThrownBy(() -> proposals.reject(proposalId)).isInstanceOf(ApiException.class);
	}

}
