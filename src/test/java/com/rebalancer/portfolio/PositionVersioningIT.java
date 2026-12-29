package com.rebalancer.portfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;

import com.rebalancer.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PositionVersioningIT {

	@Autowired
	private PositionRepository positions;

	@Autowired
	private JdbcTemplate jdbc;

	private Position position;

	@BeforeEach
	void createPosition() {
		UUID portfolioId = jdbc.queryForObject("select id from portfolio where name = 'Growth'", UUID.class);
		// UTIJ is in no model, so the demo portfolio does not hold it
		UUID instrumentId = jdbc.queryForObject("select id from instrument where ticker = 'UTIJ'", UUID.class);
		position = positions.saveAndFlush(new Position(portfolioId, instrumentId, new BigDecimal("100"), BigDecimal.ONE));
	}

	@AfterEach
	void deletePosition() {
		jdbc.update("delete from position where id = ?", position.getId());
	}

	@Test
	void aStaleUpdateFailsInsteadOfOverwritingANewerOne() {
		// Two readers load the same version
		Position first = positions.findById(position.getId()).orElseThrow();
		Position second = positions.findById(position.getId()).orElseThrow();

		first.setQuantity(new BigDecimal("150"));
		positions.saveAndFlush(first);

		// Spring wraps JPA's OptimisticLockException in its own type
		second.setQuantity(new BigDecimal("50"));
		assertThatThrownBy(() -> positions.saveAndFlush(second))
				.isInstanceOf(ObjectOptimisticLockingFailureException.class);

		assertThat(positions.findById(position.getId()).orElseThrow().getQuantity()).isEqualByComparingTo("150");
	}

}
