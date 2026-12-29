package com.rebalancer.rebalance;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import com.rebalancer.TestPortfolios;
import com.rebalancer.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class ApproveProposalIdempotencyIT {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ProposalService proposals;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID portfolioId;

	private UUID proposalId;

	private String key;

	@BeforeEach
	void createProposal() {
		TestPortfolios portfolios = new TestPortfolios(jdbc);
		portfolioId = portfolios.create("1000000");
		portfolios.target(portfolioId, "TSYF", "0.50");
		portfolios.target(portfolioId, "TECA", "0.08");
		proposalId = proposals.propose(portfolioId).id();
		key = UUID.randomUUID().toString();
	}

	@Test
	void theSameKeyTwiceCreatesOneSetOfOrdersAndReturnsTheSameResponse() throws Exception {
		MockHttpServletResponse first = approve(key, "looks good");
		MockHttpServletResponse second = approve(key, "looks good");

		assertThat(first.getStatus()).isEqualTo(200);
		assertThat(second.getStatus()).isEqualTo(200);
		assertThat(second.getContentAsString()).isEqualTo(first.getContentAsString());
		assertThat(orderCount()).isEqualTo(2);
	}

	@Test
	void theSameKeyWithADifferentBodyIsRefused() throws Exception {
		approve(key, "looks good");

		assertThat(approve(key, "something else").getStatus()).isEqualTo(422);
		assertThat(orderCount()).isEqualTo(2);
	}

	@Test
	void eightRequestsAtTheSameMomentCreateOneSetOfOrders() throws Exception {
		try (ExecutorService threads = Executors.newFixedThreadPool(8)) {
			Callable<Integer> request = () -> approve(key, "looks good").getStatus();
			List<Future<Integer>> results = threads.invokeAll(IntStream.range(0, 8).mapToObj(i -> request).toList());

			for (Future<Integer> result : results) {
				assertThat(result.get()).isEqualTo(200);
			}
		}
		assertThat(orderCount()).isEqualTo(2);
	}

	@Test
	void aSecondApprovalUnderANewKeyIsAConflict() throws Exception {
		approve(key, "looks good");

		assertThat(approve(UUID.randomUUID().toString(), "looks good").getStatus()).isEqualTo(409);
		assertThat(orderCount()).isEqualTo(2);
	}

	@Test
	void theKeyIsRequired() throws Exception {
		assertThat(approve(null, "looks good").getStatus()).isEqualTo(400);
		assertThat(orderCount()).isZero();
	}

	@Test
	void complianceIsCheckedAgainAtApproval() throws Exception {
		jdbc.update("insert into restricted_ticker (ticker, reason) values ('TECA', 'added after the proposal')");
		try {
			assertThat(approve(key, "looks good").getStatus()).isEqualTo(409);
			assertThat(orderCount()).isZero();
		}
		finally {
			jdbc.update("delete from restricted_ticker where ticker = 'TECA'");
		}

		// A refused approval does not use up the key, so the same request can succeed later
		assertThat(approve(key, "looks good").getStatus()).isEqualTo(200);
	}

	@Test
	void approvalAlsoStoresAnEventForEveryOrder() throws Exception {
		approve(key, "looks good");

		assertThat(jdbc.queryForObject("select count(*) from outbox_event where message_key = ?", Long.class,
				portfolioId.toString())).isEqualTo(2);
	}

	private MockHttpServletResponse approve(String idempotencyKey, String comment) throws Exception {
		MockHttpServletRequestBuilder request = MockMvcRequestBuilders
				.post("/api/v1/rebalance-proposals/{id}/approve", proposalId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"comment\": \"" + comment + "\"}");
		if (idempotencyKey != null) {
			request.header("Idempotency-Key", idempotencyKey);
		}
		return mvc.perform(request).andReturn().getResponse();
	}

	private long orderCount() {
		return jdbc.queryForObject("select count(*) from orders where portfolio_id = ?", Long.class, portfolioId);
	}

}
