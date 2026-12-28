package com.rebalancer.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import com.rebalancer.TestcontainersConfiguration;
import com.rebalancer.common.ApiException;
import com.rebalancer.idempotency.IdempotentRequests;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ReviewInboxIT {

	@Autowired
	private ReviewInbox inbox;

	@Autowired
	private IdempotentRequests requests;

	@Autowired
	private ApplicationEventPublisher events;

	private final String subject = UUID.randomUUID().toString();

	@Test
	void repeatedSignalsRaiseTheCountOfOneCase() {
		signalAndWait(1);
		signalAndWait(2);
		signalAndWait(3);
	}

	@Test
	void aRepeatedRequestOpensALowCaseAndAReusedKeyAHighOne() {
		requests.once(subject, "body", String.class, () -> "response");
		requests.once(subject, "body", String.class, () -> "response");
		assertThatThrownBy(() -> requests.once(subject, "other body", String.class, () -> "response"))
				.isInstanceOf(ApiException.class);

		await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(cases())
				.extracting(ReviewCase::type).containsExactlyInAnyOrder(ReviewType.DUPLICATE_REQUEST, ReviewType.KEY_REUSED));
	}

	@Test
	void aSignalAfterResolvingOpensANewCase() {
		signalAndWait(1);
		UUID first = cases().getFirst().id();

		inbox.acknowledge(first);
		assertThat(cases().getFirst().status()).isEqualTo(ReviewStatus.ACKNOWLEDGED);
		inbox.resolve(first);
		assertThatThrownBy(() -> inbox.resolve(first)).isInstanceOf(ApiException.class);

		events.publishEvent(new ReviewSignal(ReviewType.DUPLICATE_FILL, subject, "test"));
		await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(cases()).hasSize(2)
				.extracting(ReviewCase::status).containsExactlyInAnyOrder(ReviewStatus.RESOLVED, ReviewStatus.OPEN));
	}

	@Test
	void hidesPartOfRealAddressesBecauseTheDemoIsPublic() {
		assertThat(ReviewCase.publicSubject(ReviewType.IP_BLOCKED, "198.51.100.7")).isEqualTo("198.51.x.x");
		assertThat(ReviewCase.publicSubject(ReviewType.IP_BLOCKED, "2001:db8:1:2::3")).isEqualTo("2001:db8:x");
		// The click storm's address is reserved for documentation and belongs to nobody
		assertThat(ReviewCase.publicSubject(ReviewType.IP_BLOCKED, "203.0.113.42")).isEqualTo("203.0.113.42");
	}

	private void signalAndWait(int expectedCount) {
		events.publishEvent(new ReviewSignal(ReviewType.DUPLICATE_FILL, subject, "test"));
		await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(cases()).singleElement()
				.satisfies(found -> assertThat(found.count()).isEqualTo(expectedCount)));
	}

	private List<ReviewCase> cases() {
		return inbox.latest().stream().filter(found -> found.subject().equals(subject)).toList();
	}

}
