package com.rebalancer.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.rebalancer.TestcontainersConfiguration;
import com.rebalancer.market.MarketEvent;
import com.rebalancer.market.MarketEventService;
import com.rebalancer.rebalance.ProposalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "demo.admin-key=test-key")
@AutoConfigureMockMvc
class DemoResetIT {

	private static final String GROWTH = "(select id from portfolio where name = 'Growth')";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private MarketEventService marketEvents;

	@Autowired
	private ProposalService proposals;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void finishOrdersOfOtherTests() {
		jdbc.update("update orders set created_at = now() - interval '1 hour'");
		jdbc.update("update fill set occurred_at = now() - interval '1 hour'");
	}

	@Test
	void theCorrectKeyRestoresTheStartingData() throws Exception {
		List<Map<String, Object>> positions = seededPositions();
		List<Map<String, Object>> prices = prices();
		marketEvents.trigger(MarketEvent.TECH_IPO);
		jdbc.update("update instrument_price set price = price * 0.5 where instrument_id in (select id from instrument where sector = 'Technology')");
		jdbc.update("update position set quantity = quantity + 10 where portfolio_id = " + GROWTH);
		jdbc.update("update cash_balance set amount = 5 where portfolio_id = " + GROWTH);
		proposals.propose(jdbc.queryForObject("select id from portfolio where name = 'Growth'", UUID.class));

		assertThat(reset("test-key")).isEqualTo(204);

		assertThat(seededPositions()).isEqualTo(positions);
		assertThat(prices()).isEqualTo(prices);
		assertThat(jdbc.queryForObject("""
				select sum(target_weight) from model_weight where model_id = (select id from model where name = 'Growth')
				""", BigDecimal.class)).isEqualByComparingTo("0.98");
		assertThat(rows("instrument where ticker = 'NOVA'")).isZero();
		assertThat(rows("rebalance_proposal")).isZero();
		assertThat(rows("orders")).isZero();
		assertThat(rows("review_case")).isZero();
		assertThat(rows("idempotency_record")).isZero();
		assertThat(rows("portfolio_value")).isZero();
	}

	@Test
	void theDemoCanBeResetTwice() throws Exception {
		assertThat(reset("test-key")).isEqualTo(204);
		assertThat(reset("test-key")).isEqualTo(204);
	}

	@Test
	void aWrongOrMissingKeyIsRefused() throws Exception {
		assertThat(reset("wrong")).isEqualTo(403);
		assertThat(reset("")).isEqualTo(403);
		assertThat(reset(null)).isEqualTo(403);
	}

	@Test
	void aResetWaitsForOrdersThatAreStillFilling() throws Exception {
		UUID orderId = UUID.randomUUID();
		jdbc.update("""
				insert into orders (id, client_order_id, portfolio_id, instrument_id, ticker, side, quantity, status, created_at)
				select ?, ?, %s, id, ticker, 'BUY', 100, 'NEW', now() from instrument where ticker = 'TECA'
				""".formatted(GROWTH), orderId, orderId.toString());

		assertThat(reset("test-key")).isEqualTo(409);
		assertThat(rows("orders where id = '" + orderId + "'")).isEqualTo(1);
	}

	private int reset(String key) throws Exception {
		MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post("/api/v1/demo/reset");
		if (key != null) {
			request.header("X-Admin-Key", key);
		}
		return mvc.perform(request).andReturn().getResponse().getStatus();
	}

	private int rows(String table) {
		return jdbc.queryForObject("select count(*) from " + table, Integer.class);
	}

	private List<Map<String, Object>> seededPositions() {
		return jdbc.queryForList("""
				select p.name, i.ticker, x.quantity, x.avg_cost, c.amount
				from position x join portfolio p on p.id = x.portfolio_id join instrument i on i.id = x.instrument_id
				join cash_balance c on c.portfolio_id = p.id
				where p.name in ('Growth', 'Balanced', 'Defensive') order by p.name, i.ticker
				""");
	}

	private List<Map<String, Object>> prices() {
		return jdbc.queryForList(
				"select i.ticker, x.price from instrument_price x join instrument i on i.id = x.instrument_id order by 1");
	}

}
