package com.rebalancer.ratelimit;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import com.rebalancer.ratelimit.RateLimitDecision.Outcome;
import org.springframework.stereotype.Component;

/**
 * Shows what happens when one address floods the app. The requests go straight to the rate limiter, so
 * nobody has to flood the real server.
 */
@Component
public class ClickStorm {

	private static final int REQUESTS = 5_000;

	private final IpRateLimiter limiter;

	ClickStorm(IpRateLimiter limiter) {
		this.limiter = limiter;
	}

	public Result run() {
		// 203.0.113.0/24 is reserved for documentation, so this can never be a real visitor
		String address = "203.0.113." + ThreadLocalRandom.current().nextInt(1, 255);
		Map<Outcome, Integer> counts = new EnumMap<>(Outcome.class);
		for (int i = 0; i < REQUESTS; i++) {
			counts.merge(limiter.check(address).outcome(), 1, Integer::sum);
		}
		return new Result(address, REQUESTS, counts.getOrDefault(Outcome.ALLOWED, 0),
				counts.getOrDefault(Outcome.REFUSED, 0), counts.getOrDefault(Outcome.BLOCKED, 0));
	}

	public record Result(String address, int sent, int allowed, int refused, int blocked) {
	}

}
