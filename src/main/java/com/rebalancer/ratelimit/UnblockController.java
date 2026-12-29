package com.rebalancer.ratelimit;

import java.util.UUID;

import com.rebalancer.review.ReviewCase;
import com.rebalancer.review.ReviewInbox;
import com.rebalancer.review.ReviewType;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class UnblockController {

	private final IpRateLimiter limiter;

	private final ReviewInbox inbox;

	UnblockController(IpRateLimiter limiter, ReviewInbox inbox) {
		this.limiter = limiter;
		this.inbox = inbox;
	}

	@PostMapping("/api/v1/review-cases/{id}/unblock")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void unblock(@PathVariable UUID id) {
		ReviewCase found = inbox.find(id);
		if (found.type() != ReviewType.IP_BLOCKED) {
			throw new UnblockRefusedException("Case " + id + " is not about a blocked address");
		}
		// The demo has no login, so an abuser could otherwise unblock themselves from a second address
		if (!found.simulated()) {
			throw new UnblockRefusedException("Real addresses are unblocked automatically after the waiting time");
		}
		limiter.unblock(found.subject());
		inbox.resolve(id);
	}

}
