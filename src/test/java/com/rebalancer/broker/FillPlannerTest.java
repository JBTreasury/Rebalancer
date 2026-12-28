package com.rebalancer.broker;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import com.rebalancer.common.Side;
import org.junit.jupiter.api.Test;

class FillPlannerTest {

	private static final BigDecimal PRICE = new BigDecimal("100.0000");

	private final FillPlanner planner = new FillPlanner();

	@Test
	void fillsAddUpToTheOrderInWholeLots() {
		IntStream.range(0, 200).forEach(i -> {
			List<PlannedFill> fills = plan("order" + i, Side.BUY, "370");

			assertThat(fills.stream().map(PlannedFill::quantity).reduce(BigDecimal.ZERO, BigDecimal::add))
					.isEqualByComparingTo("370");
			assertThat(fills).allSatisfy(fill -> {
				assertThat(fill.quantity()).isPositive();
				assertThat(fill.quantity().remainder(BigDecimal.TEN)).isEqualByComparingTo("0");
			});
		});
	}

	@Test
	void someOrdersFillInSeveralParts() {
		assertThat(IntStream.range(0, 200).map(i -> plan("order" + i, Side.BUY, "370").size()).distinct().sorted())
				.containsExactly(1, 2, 3);
	}

	@Test
	void slippageNeverFavoursUsAndStaysSmall() {
		IntStream.range(0, 200).forEach(i -> {
			assertThat(plan("order" + i, Side.BUY, "370")).allSatisfy(fill ->
					assertThat(fill.price()).isBetween(PRICE, new BigDecimal("100.05")));
			assertThat(plan("order" + i, Side.SELL, "370")).allSatisfy(fill ->
					assertThat(fill.price()).isBetween(new BigDecimal("99.95"), PRICE));
		});
	}

	@Test
	void theSameOrderAlwaysGetsTheSameFillsAndExecutionIds() {
		assertThat(plan("order", Side.BUY, "370")).isEqualTo(plan("order", Side.BUY, "370"));
	}

	@Test
	void everyFillHasItsOwnExecutionId() {
		List<String> ids = IntStream.range(0, 200).boxed()
				.flatMap(i -> plan("order" + i, Side.BUY, "370").stream())
				.map(PlannedFill::execId).toList();

		assertThat(ids).doesNotHaveDuplicates();
	}

	private List<PlannedFill> plan(String order, Side side, String quantity) {
		return planner.plan(UUID.nameUUIDFromBytes(order.getBytes()), side, new BigDecimal(quantity), 10, PRICE);
	}

}
