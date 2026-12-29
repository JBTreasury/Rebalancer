package com.rebalancer.ratelimit;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param requests requests each address may send per window
 * @param refusalsBeforeBlock refused requests that are forgiven before the address is blocked
 * @param trustedProxies how many proxies in front of the app add to X-Forwarded-For; 0 ignores the header
 */
@ConfigurationProperties("rate-limit")
record RateLimitSettings(int requests, Duration window, int refusalsBeforeBlock, Duration blockDuration,
		int trustedProxies) {
}
