package com.rebalancer.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import com.rebalancer.TestPortfolios;
import com.rebalancer.TestcontainersConfiguration;
import com.rebalancer.rebalance.ProposalService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureGraphQlTester
class DashboardQueryIT {

	private static final String DASHBOARD = """
			{
			  market { day time speed seed recessionActive }
			  portfolios {
			    id name totalValue maxDrift
			    holdings { ticker drift }
			    valueHistory { time value }
			    openProposal { id approvable trades { ticker side quantity } compliance { rule status detail } }
			    orders { ticker status filledQuantity }
			  }
			}
			""";

	@Autowired
	private ExecutionGraphQlServiceTester graphQl;

	@Autowired
	private ProposalService proposals;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void theDashboardQueryReturnsTheDemoPortfolios() {
		graphQl.document(DASHBOARD).execute()
				.path("portfolios[*].name").entityList(String.class).contains("Growth", "Balanced", "Defensive")
				.path("market.seed").entity(Integer.class).isEqualTo(42);
	}

	@Test
	void morePortfoliosDoNotMeanMoreDatabaseQueries() {
		portfolioWithProposal();
		queriesUsed(); // the first call also loads the market once, so it does not count
		long before = queriesUsed();

		portfolioWithProposal();
		portfolioWithProposal();
		portfolioWithProposal();

		assertThat(queriesUsed()).isEqualTo(before);
	}

	private void portfolioWithProposal() {
		TestPortfolios portfolios = new TestPortfolios(jdbc);
		UUID id = portfolios.create("1000000");
		portfolios.target(id, "TSYF", "0.50");
		proposals.propose(id);
	}

	private long queriesUsed() {
		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		statistics.setStatisticsEnabled(true);
		statistics.clear();
		graphQl.document(DASHBOARD).execute().errors().verify();
		long queries = statistics.getPrepareStatementCount();
		statistics.setStatisticsEnabled(false);
		return queries;
	}

}
