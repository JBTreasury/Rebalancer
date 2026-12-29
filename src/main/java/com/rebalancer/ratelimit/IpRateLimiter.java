package com.rebalancer.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.rebalancer.ratelimit.RateLimitDecision.Outcome;
import com.rebalancer.review.ReviewSignal;
import com.rebalancer.review.ReviewType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Counts requests per address and blocks addresses that keep going after being refused. The counts are
 * in memory, so they reset on a restart and would need a shared store such as Redis with more than one
 * copy of the app.
 */
@Component
class IpRateLimiter {

	private final RateLimitSettings settings;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	private final Map<String, Client> clients = new ConcurrentHashMap<>();

	IpRateLimiter(RateLimitSettings settings, Clock clock, ApplicationEventPublisher events) {
		this.settings = settings;
		this.clock = clock;
		this.events = events;
	}

	RateLimitDecision check(String address) {
		Instant now = clock.instant();
		// compute() locks one address at a time, so simultaneous requests are all counted
		Client client = clients.compute(address, (key, known) -> next(known, now));
		if (client.justBlocked()) {
			events.publishEvent(new ReviewSignal(ReviewType.IP_BLOCKED, address, "Blocked for %d minutes after more than %d requests in %d seconds"
					.formatted(settings.blockDuration().toMinutes(), settings.requests(), settings.window().toSeconds())));
		}
		if (client.blockedUntil() != null) {
			return new RateLimitDecision(Outcome.BLOCKED, Duration.between(now, client.blockedUntil()));
		}
		if (client.requests() > settings.requests()) {
			return new RateLimitDecision(Outcome.REFUSED,
					Duration.between(now, client.windowStart().plus(settings.window())));
		}
		return new RateLimitDecision(Outcome.ALLOWED, Duration.ZERO);
	}

	void unblock(String address) {
		clients.remove(address);
	}

	private Client next(Client client, Instant now) {
		if (client == null || isStale(client, now)) {
			return new Client(now, 1, 0, null, false);
		}
		if (client.blockedUntil() != null) {
			return new Client(client.windowStart(), client.requests(), client.refusals(), client.blockedUntil(), false);
		}
		if (!now.isBefore(client.windowStart().plus(settings.window()))) {
			return new Client(now, 1, client.refusals(), null, false);
		}
		int requests = client.requests() + 1;
		int refusals = requests > settings.requests() ? client.refusals() + 1 : client.refusals();
		boolean block = refusals > settings.refusalsBeforeBlock();
		return new Client(client.windowStart(), requests, refusals, block ? now.plus(settings.blockDuration()) : null,
				block);
	}

	/** The block has ended, or the address stayed quiet for a whole window, so its past is forgotten. */
	private boolean isStale(Client client, Instant now) {
		if (client.blockedUntil() != null) {
			return !now.isBefore(client.blockedUntil());
		}
		return !now.isBefore(client.windowStart().plus(settings.window().multipliedBy(2)));
	}

	/** Without this, every address that ever visited would stay in memory. */
	@Scheduled(fixedDelay = 60_000)
	void forgetStaleClients() {
		Instant now = clock.instant();
		clients.values().removeIf(client -> isStale(client, now));
	}

	private record Client(Instant windowStart, int requests, int refusals, Instant blockedUntil, boolean justBlocked) {
	}

}
