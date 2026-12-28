package com.rebalancer.market;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;

import com.rebalancer.TestcontainersConfiguration;
import com.rebalancer.common.ApiException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional // rolls back, so the new stock does not leak into other tests
class MarketEventServiceIT {

	@Autowired
	private MarketEventService events;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	@Test
	void ipoGivesTheGrowthModelAThreePercentTargetAndKeepsTheCashTarget() {
		events.trigger(MarketEvent.TECH_IPO);
		entityManager.flush();

		assertThat(growth("select w.target_weight", "and i.ticker = 'NOVA'")).isEqualByComparingTo("0.03");
		assertThat(growth("select sum(w.target_weight)", "")).isCloseTo(new BigDecimal("0.98"),
				within(new BigDecimal("0.0001")));
	}

	@Test
	void ipoCanHappenOnlyOnce() {
		events.trigger(MarketEvent.TECH_IPO);

		assertThatThrownBy(() -> events.trigger(MarketEvent.TECH_IPO)).isInstanceOf(ApiException.class)
				.hasMessageContaining("NOVA is already trading");
	}

	private BigDecimal growth(String select, String condition) {
		return jdbc.queryForObject(select + """
				 from model_weight w
				join model m on m.id = w.model_id
				join instrument i on i.id = w.instrument_id
				where m.name = 'Growth'
				""" + condition, BigDecimal.class);
	}

}
