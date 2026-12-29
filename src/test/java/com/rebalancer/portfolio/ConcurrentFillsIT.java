package com.rebalancer.portfolio;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.rebalancer.TestPortfolios;
import com.rebalancer.TestcontainersConfiguration;
import com.rebalancer.common.Side;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ConcurrentFillsIT {

	@Autowired
	private PortfolioFills fills;

	@Autowired
	private JdbcTemplate jdbc;

	private TestPortfolios portfolios;

	private UUID portfolioId;

	@BeforeEach
	void createPortfolio() {
		portfolios = new TestPortfolios(jdbc);
		portfolioId = portfolios.create("100000");
	}

	@RepeatedTest(5)
	void twoFillsAtTheSameMomentBothCount() throws Exception {
		portfolios.hold(portfolioId, "TECA", "100");

		atTheSameMoment(buy("exec-1-" + portfolioId, "30"), buy("exec-2-" + portfolioId, "20"));

		assertThat(quantity()).isEqualByComparingTo("150");
		assertThat(cash()).isEqualByComparingTo("99500");
	}

	@RepeatedTest(5)
	void twoFillsThatBothOpenAPositionBothCount() throws Exception {
		atTheSameMoment(buy("exec-1-" + portfolioId, "30"), buy("exec-2-" + portfolioId, "20"));

		assertThat(quantity()).isEqualByComparingTo("50");
	}

	@RepeatedTest(5)
	void theSameFillDeliveredTwiceAtOnceCountsOnce() throws Exception {
		atTheSameMoment(buy("exec-1-" + portfolioId, "30"), buy("exec-1-" + portfolioId, "30"));

		assertThat(quantity()).isEqualByComparingTo("30");
		assertThat(cash()).isEqualByComparingTo("99700");
	}

	@Test
	void buyingMoreAveragesTheCostAndSellingLeavesItAlone() {
		fills.apply(new PortfolioFill("a-" + portfolioId, portfolioId, "TECA", Side.BUY, new BigDecimal("10"),
				new BigDecimal("10")));
		fills.apply(new PortfolioFill("b-" + portfolioId, portfolioId, "TECA", Side.BUY, new BigDecimal("30"),
				new BigDecimal("20")));
		fills.apply(new PortfolioFill("c-" + portfolioId, portfolioId, "TECA", Side.SELL, new BigDecimal("15"),
				new BigDecimal("50")));

		assertThat(quantity()).isEqualByComparingTo("25");
		assertThat(jdbc.queryForObject("select avg_cost from position where portfolio_id = ?", BigDecimal.class,
				portfolioId)).isEqualByComparingTo("17.5");
		// 100,000 - 100 - 600 + 750
		assertThat(cash()).isEqualByComparingTo("100050");
	}

	private PortfolioFill buy(String execId, String quantity) {
		return new PortfolioFill(execId, portfolioId, "TECA", Side.BUY, new BigDecimal(quantity), BigDecimal.TEN);
	}

	private void atTheSameMoment(PortfolioFill first, PortfolioFill second) throws Exception {
		CyclicBarrier start = new CyclicBarrier(2);
		try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
			List<Callable<Void>> tasks = List.of(first, second).stream()
					.<Callable<Void>>map(fill -> () -> {
						start.await();
						fills.apply(fill);
						return null;
					})
					.toList();
			for (Future<Void> result : threads.invokeAll(tasks)) {
				result.get();
			}
		}
	}

	private BigDecimal quantity() {
		return jdbc.queryForObject("select quantity from position where portfolio_id = ?", BigDecimal.class, portfolioId);
	}

	private BigDecimal cash() {
		return jdbc.queryForObject("select amount from cash_balance where portfolio_id = ?", BigDecimal.class, portfolioId);
	}

}
