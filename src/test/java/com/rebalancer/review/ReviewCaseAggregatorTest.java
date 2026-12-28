package com.rebalancer.review;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class ReviewCaseAggregatorTest {

	private final ReviewCaseAggregator aggregator = new ReviewCaseAggregator();

	@Test
	void fiveDuplicatesMakeOneCaseWithACountOfFive() {
		IntStream.range(0, 5).forEach(i -> aggregator.add(signal(ReviewType.DUPLICATE_REQUEST, "key-1")));

		assertThat(aggregator.drain()).singleElement().satisfies(group -> {
			assertThat(group.signal().subject()).isEqualTo("key-1");
			assertThat(group.count()).isEqualTo(5);
		});
	}

	@Test
	void differentSubjectsAndTypesStaySeparate() {
		aggregator.add(signal(ReviewType.DUPLICATE_REQUEST, "key-1"));
		aggregator.add(signal(ReviewType.DUPLICATE_REQUEST, "key-2"));
		aggregator.add(signal(ReviewType.KEY_REUSED, "key-1"));

		assertThat(aggregator.drain()).hasSize(3);
	}

	@Test
	void keyReuseAndBlockedAddressesAreHighSeverityAndDuplicatesAreLow() {
		assertThat(ReviewType.KEY_REUSED.severity()).isEqualTo(Severity.HIGH);
		assertThat(ReviewType.IP_BLOCKED.severity()).isEqualTo(Severity.HIGH);
		assertThat(ReviewType.DUPLICATE_REQUEST.severity()).isEqualTo(Severity.LOW);
		assertThat(ReviewType.DUPLICATE_FILL.severity()).isEqualTo(Severity.LOW);
	}

	@Test
	void drainingStartsAgainFromZero() {
		aggregator.add(signal(ReviewType.DUPLICATE_FILL, "exec-1"));
		aggregator.drain();

		assertThat(aggregator.drain()).isEmpty();
	}

	@Test
	void signalsFromManyThreadsAreAllCounted() {
		IntStream.range(0, 10_000).parallel()
				.forEach(i -> aggregator.add(signal(ReviewType.DUPLICATE_REQUEST, "key-" + i % 4)));

		List<ReviewCaseAggregator.Group> groups = aggregator.drain();
		assertThat(groups).hasSize(4).allSatisfy(group -> assertThat(group.count()).isEqualTo(2_500));
	}

	private static ReviewSignal signal(ReviewType type, String subject) {
		return new ReviewSignal(type, subject, "detail");
	}

}
