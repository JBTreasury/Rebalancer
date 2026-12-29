package com.rebalancer.ratelimit;

import java.time.Duration;

record RateLimitDecision(Outcome outcome, Duration retryAfter) {

	enum Outcome {

		ALLOWED, REFUSED, BLOCKED

	}

}
