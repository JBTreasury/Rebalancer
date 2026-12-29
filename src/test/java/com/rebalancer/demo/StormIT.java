package com.rebalancer.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.rebalancer.TestPortfolios;
import com.rebalancer.TestcontainersConfiguration;
import com.rebalancer.rebalance.ProposalService;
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

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class StormIT {

	private static final Duration LIMIT = Duration.ofSeconds(30);

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ProposalService proposals;

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void aRetryStormChangesNothingAndShowsUpInTheInbox() throws Exception {
		TestPortfolios portfolios = new TestPortfolios(jdbc);
		UUID portfolioId = portfolios.create("1000000");
		portfolios.target(portfolioId, "TSYF", "0.50");
		UUID proposalId = proposals.propose(portfolioId).id();
		String key = "approve-" + proposalId;
		mvc.perform(MockMvcRequestBuilders.post("/api/v1/rebalance-proposals/{id}/approve", proposalId)
				.header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content("{}"));
		// Positions are updated separately from orders, so an order can be filled before its last shares arrive
		await().atMost(LIMIT).ignoreExceptions().untilAsserted(() -> assertThat(quantity(portfolioId)).isEqualByComparingTo(
				jdbc.queryForObject("select quantity from orders where portfolio_id = ? and status = 'FILLED'",
						BigDecimal.class, portfolioId)));
		BigDecimal before = quantity(portfolioId);

		MockHttpServletResponse response = post("/api/v1/demo/retry-storm", Map.of("portfolioId", portfolioId));

		assertThat(response.getStatus()).isEqualTo(200);
		assertThat(JsonPath.<Integer>read(response.getContentAsString(), "$.approvalsSent")).isEqualTo(5);
		assertThat(JsonPath.<Integer>read(response.getContentAsString(), "$.fillsSent")).isEqualTo(5);
		assertThat(JsonPath.<Integer>read(response.getContentAsString(), "$.newOrders")).isZero();
		await().atMost(LIMIT).untilAsserted(() -> {
			assertThat(signals("DUPLICATE_REQUEST", key)).containsExactly(5);
			assertThat(jdbc.queryForList("""
					select signals from review_case where type = 'DUPLICATE_FILL' and subject in (
						select exec_id from fill join orders on orders.id = order_id where portfolio_id = ?)
					""", Integer.class, portfolioId)).containsExactly(5);
		});
		assertThat(quantity(portfolioId)).isEqualByComparingTo(before);
	}

	@Test
	void aRetryStormNeedsAnApprovedProposalToRepeat() throws Exception {
		UUID portfolioId = new TestPortfolios(jdbc).create("1000");

		assertThat(post("/api/v1/demo/retry-storm", Map.of("portfolioId", portfolioId)).getStatus()).isEqualTo(409);
	}

	@Test
	void aClickStormIsRefusedThenBlockedAndTheAddressCanBeUnblocked() throws Exception {
		MockHttpServletResponse response = post("/api/v1/demo/click-storm", Map.of());

		String body = response.getContentAsString();
		String address = JsonPath.read(body, "$.address");
		assertThat(address).startsWith("203.0.113.");
		assertThat(JsonPath.<Integer>read(body, "$.allowed")).isEqualTo(100);
		assertThat(JsonPath.<Integer>read(body, "$.refused")).isEqualTo(50);
		assertThat(JsonPath.<Integer>read(body, "$.blocked")).isEqualTo(4850);
		await().atMost(LIMIT).untilAsserted(() -> assertThat(signals("IP_BLOCKED", address)).containsExactly(1));

		UUID caseId = jdbc.queryForObject("select id from review_case where type = 'IP_BLOCKED' and subject = ?",
				UUID.class, address);
		assertThat(post("/api/v1/review-cases/" + caseId + "/unblock", Map.of()).getStatus()).isEqualTo(204);
		assertThat(jdbc.queryForObject("select status from review_case where id = ?", String.class, caseId))
				.isEqualTo("RESOLVED");
	}

	@Test
	void aRealAddressCannotBeUnblockedByAVisitor() throws Exception {
		UUID caseId = UUID.randomUUID();
		jdbc.update("""
				insert into review_case (id, type, subject, detail, status, signals)
				values (?, 'IP_BLOCKED', ?, 'test', 'OPEN', 1)
				""", caseId, "198.51.100.7");

		assertThat(post("/api/v1/review-cases/" + caseId + "/unblock", Map.of()).getStatus()).isEqualTo(409);
	}

	private MockHttpServletResponse post(String path, Map<String, Object> body) throws Exception {
		String json = body.isEmpty() ? "{}" : "{\"portfolioId\":\"" + body.get("portfolioId") + "\"}";
		return mvc.perform(MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(json))
				.andReturn().getResponse();
	}

	private List<Integer> signals(String type, String subject) {
		return jdbc.queryForList("select signals from review_case where type = ? and subject = ?", Integer.class, type,
				subject);
	}

	private BigDecimal quantity(UUID portfolioId) {
		return jdbc.queryForObject("select coalesce(sum(quantity), 0) from position where portfolio_id = ?",
				BigDecimal.class, portfolioId);
	}

}
