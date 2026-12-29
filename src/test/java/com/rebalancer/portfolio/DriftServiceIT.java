package com.rebalancer.portfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import com.rebalancer.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class DriftServiceIT {

	@Autowired
	private DriftService driftService;

	@Autowired
	private PortfolioRepository portfolios;

	@Test
	void demoPortfoliosStartCloseToTheirTargets() {
		List<Portfolio> demo = portfolios.findAll().stream()
				.filter(portfolio -> Set.of("Growth", "Balanced", "Defensive").contains(portfolio.getName()))
				.toList();

		assertThat(demo).hasSize(3).allSatisfy(portfolio -> {
			DriftReport report = driftService.driftFor(portfolio.getId());

			assertThat(report.totalValue()).isEqualByComparingTo("10000000");
			assertThat(report.holdings()).isNotEmpty().allSatisfy(holding ->
					assertThat(holding.drift()).isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.001"))));
		});
	}

}
