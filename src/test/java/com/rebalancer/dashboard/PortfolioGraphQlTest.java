package com.rebalancer.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.rebalancer.history.ValueHistory;
import com.rebalancer.history.ValuePoint;
import com.rebalancer.instrument.PricedInstrument;
import com.rebalancer.orders.OrderService;
import com.rebalancer.portfolio.DriftReport;
import com.rebalancer.portfolio.HoldingDrift;
import com.rebalancer.portfolio.PortfolioOverview;
import com.rebalancer.portfolio.PortfolioOverviews;
import com.rebalancer.portfolio.PortfolioSnapshot;
import com.rebalancer.rebalance.ProposalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@GraphQlTest(PortfolioGraphQlController.class)
class PortfolioGraphQlTest {

	private static final UUID ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

	@Autowired
	private GraphQlTester graphQl;

	@MockitoBean
	private PortfolioOverviews overviews;

	@MockitoBean
	private ValueHistory history;

	@MockitoBean
	private OrderService orders;

	@MockitoBean
	private ProposalService proposals;

	@Test
	void returnsHoldingsAndValueHistoryInOneRequest() {
		given(overviews.find(ID)).willReturn(Optional.of(growth()));
		given(history.recent(anyCollection())).willReturn(Map.of(ID, List.of(
				new ValuePoint(1, "09:30", new BigDecimal("990")), new ValuePoint(1, "09:31", new BigDecimal("1000")))));

		GraphQlTester.Response response = graphQl.document("""
				query($id: ID!) {
				  portfolio(id: $id) {
				    name totalValue maxDrift
				    holdings { ticker sector volatility price quantity weight targetWeight drift }
				    valueHistory { day time value }
				  }
				}
				""").variable("id", ID).execute();

		response.path("portfolio.name").entity(String.class).isEqualTo("Growth");
		response.path("portfolio.totalValue").entity(Double.class).isEqualTo(1000.0);
		response.path("portfolio.maxDrift").entity(Double.class).isEqualTo(0.03);
		response.path("portfolio.holdings").entityList(Object.class).hasSize(1);
		response.path("portfolio.holdings[0].ticker").entity(String.class).isEqualTo("TECA");
		response.path("portfolio.holdings[0].volatility").entity(String.class).isEqualTo("JUMPY");
		response.path("portfolio.holdings[0].drift").entity(Double.class).isEqualTo(-0.03);
		response.path("portfolio.valueHistory[*].time").entityList(String.class).containsExactly("09:30", "09:31");
	}

	@Test
	void anUnknownIdReturnsAnErrorInsteadOfCrashing() {
		given(overviews.find(ID)).willReturn(Optional.empty());

		graphQl.document("query($id: ID!) { portfolio(id: $id) { name } }").variable("id", ID).execute()
				.errors().satisfy(errors -> {
					assertThat(errors).singleElement().satisfies(error -> {
						assertThat(error.getErrorType()).isEqualTo(ErrorType.NOT_FOUND);
						assertThat(error.getMessage()).contains(ID.toString());
					});
				});
	}

	@Test
	void aMalformedIdReturnsABadRequestError() {
		graphQl.document("{ portfolio(id: \"abc\") { name } }").execute()
				.errors().satisfy(errors -> assertThat(errors).singleElement()
						.satisfies(error -> assertThat(error.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST)));
	}

	private static PortfolioOverview growth() {
		PricedInstrument instrument = new PricedInstrument(UUID.randomUUID(), "TECA", "Tech A", UUID.randomUUID(),
				"Technology", 10, false, new BigDecimal("50"), new BigDecimal("0.36"), BigDecimal.ZERO);
		PortfolioSnapshot snapshot = new PortfolioSnapshot(ID, new BigDecimal("950"),
				List.of(new PortfolioSnapshot.Line(instrument, BigDecimal.ONE, new BigDecimal("0.08"))));
		DriftReport drift = new DriftReport(new BigDecimal("1000"), new BigDecimal("0.95"), List.of(new HoldingDrift(
				"TECA", new BigDecimal("0.05"), new BigDecimal("0.08"), new BigDecimal("-0.03"))));
		return new PortfolioOverview("Growth", snapshot, drift);
	}

}
