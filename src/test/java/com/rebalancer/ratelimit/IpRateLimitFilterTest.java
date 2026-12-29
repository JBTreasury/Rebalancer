package com.rebalancer.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import com.rebalancer.review.ReviewSignal;
import com.rebalancer.review.ReviewType;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class IpRateLimitFilterTest {

	private static final String CLIENT = "198.51.100.7";

	private final TestClock clock = new TestClock();

	private final List<Object> published = new ArrayList<>();

	// 10 requests in 10 seconds; 5 refusals lead to a 15-minute block
	private final RateLimitSettings settings = new RateLimitSettings(10, Duration.ofSeconds(10), 5,
			Duration.ofMinutes(15), 0);

	private final IpRateLimiter limiter = new IpRateLimiter(settings, clock, published::add);

	@Test
	void allowsRequestsUpToTheLimitThenAnswers429() throws Exception {
		assertThat(send(CLIENT, 10)).containsOnly(200);

		MockHttpServletResponse refused = send(CLIENT);
		assertThat(refused.getStatus()).isEqualTo(429);
		assertThat(refused.getHeader("Retry-After")).isEqualTo("10");
		assertThat(refused.getContentType()).startsWith("application/problem+json");
	}

	@Test
	void allowsRequestsAgainInTheNextWindow() throws Exception {
		send(CLIENT, 11);
		clock.advance(Duration.ofSeconds(10));

		assertThat(send(CLIENT).getStatus()).isEqualTo(200);
	}

	@Test
	void repeatedAbuseBlocksTheAddressForFifteenMinutes() throws Exception {
		assertThat(send(CLIENT, 16)).endsWith(429, 429, 429, 429, 429, 403);

		clock.advance(Duration.ofMinutes(15).minusSeconds(1));
		assertThat(send(CLIENT).getStatus()).isEqualTo(403);

		clock.advance(Duration.ofSeconds(1));
		assertThat(send(CLIENT).getStatus()).isEqualTo(200);
	}

	@Test
	void anOccasionalRefusalDoesNotAddUpToABlock() throws Exception {
		for (int i = 0; i < 20; i++) {
			assertThat(send(CLIENT, 11)).endsWith(429).doesNotContain(403);
			clock.advance(Duration.ofSeconds(20));
		}
	}

	@Test
	void otherAddressesAreNotAffected() throws Exception {
		send(CLIENT, 50);

		assertThat(send("198.51.100.8").getStatus()).isEqualTo(200);
	}

	@Test
	void aBlockIsReportedToTheReviewInboxOnce() throws Exception {
		send(CLIENT, 200);

		assertThat(published).singleElement().isInstanceOfSatisfying(ReviewSignal.class, signal -> {
			assertThat(signal.type()).isEqualTo(ReviewType.IP_BLOCKED);
			assertThat(signal.subject()).isEqualTo(CLIENT);
		});
	}

	@Test
	void anAddressCanBeUnblocked() throws Exception {
		send(CLIENT, 50);

		limiter.unblock(CLIENT);

		assertThat(send(CLIENT).getStatus()).isEqualTo(200);
	}

	@Test
	void pagesAndImagesAreNotLimited() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/index.html");
		request.setRemoteAddr(CLIENT);
		send(CLIENT, 50);

		assertThat(run(filter(0), request).getStatus()).isEqualTo(200);
	}

	@Test
	void anAddressInventedByTheClientIsIgnored() throws Exception {
		// One trusted proxy: it adds the real address at the end, after anything the client sent
		IntStream.range(0, 50).forEach(i -> forwarded(1, "10.0.0." + i + ", " + CLIENT));

		assertThat(forwarded(1, "10.0.0.99, " + CLIENT).getStatus()).isEqualTo(403);
		assertThat(forwarded(1, CLIENT + ", 198.51.100.8").getStatus()).isEqualTo(200);
	}

	@Test
	void withoutATrustedProxyTheHeaderIsIgnored() throws Exception {
		IntStream.range(0, 50).forEach(i -> forwarded(0, "10.0.0." + i));

		assertThat(forwarded(0, "10.0.0.99").getStatus()).isEqualTo(403);
	}

	private MockHttpServletResponse forwarded(int trustedProxies, String header) {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/graphql");
		request.setRemoteAddr("192.0.2.1");
		request.addHeader("X-Forwarded-For", header);
		return run(filter(trustedProxies), request);
	}

	private List<Integer> send(String address, int times) {
		return IntStream.range(0, times).mapToObj(i -> send(address).getStatus()).toList();
	}

	private MockHttpServletResponse send(String address) {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/market/events");
		request.setRemoteAddr(address);
		return run(filter(0), request);
	}

	private IpRateLimitFilter filter(int trustedProxies) {
		return new IpRateLimitFilter(limiter, new ClientAddress(trustedProxies), settings);
	}

	private static MockHttpServletResponse run(IpRateLimitFilter filter, MockHttpServletRequest request) {
		MockHttpServletResponse response = new MockHttpServletResponse();
		try {
			filter.doFilter(request, response, new MockFilterChain());
		}
		catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
		return response;
	}

	private static class TestClock extends Clock {

		private Instant now = Instant.parse("2026-01-01T00:00:00Z");

		void advance(Duration duration) {
			now = now.plus(duration);
		}

		@Override
		public Instant instant() {
			return now;
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

	}

}
