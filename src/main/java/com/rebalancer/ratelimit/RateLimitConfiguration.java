package com.rebalancer.ratelimit;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(RateLimitSettings.class)
class RateLimitConfiguration {

	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

	@Bean
	ClientAddress clientAddress(RateLimitSettings settings) {
		return new ClientAddress(settings.trustedProxies());
	}

	// Declared here rather than with @Component, so controller slice tests start without it
	@Bean
	IpRateLimitFilter ipRateLimitFilter(IpRateLimiter limiter, ClientAddress clientAddress, RateLimitSettings settings) {
		return new IpRateLimitFilter(limiter, clientAddress, settings);
	}

}
