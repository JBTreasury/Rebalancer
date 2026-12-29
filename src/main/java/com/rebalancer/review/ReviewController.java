package com.rebalancer.review;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/review-cases/{id}")
class ReviewController {

	private final ReviewInbox inbox;

	ReviewController(ReviewInbox inbox) {
		this.inbox = inbox;
	}

	@PostMapping("/acknowledge")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void acknowledge(@PathVariable UUID id) {
		inbox.acknowledge(id);
	}

	@PostMapping("/resolve")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void resolve(@PathVariable UUID id) {
		inbox.resolve(id);
	}

}
