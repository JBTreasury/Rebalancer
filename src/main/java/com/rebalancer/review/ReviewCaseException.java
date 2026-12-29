package com.rebalancer.review;

import java.util.UUID;

import com.rebalancer.common.ApiException;
import org.springframework.http.HttpStatus;

class ReviewCaseException extends ApiException {

	private ReviewCaseException(HttpStatus status, String title, String detail) {
		super(status, title, detail);
	}

	static ReviewCaseException notFound(UUID id) {
		return new ReviewCaseException(HttpStatus.NOT_FOUND, "Review case not found", "No review case has id " + id);
	}

	static ReviewCaseException wrongStatus(UUID id, ReviewStatus wanted) {
		return new ReviewCaseException(HttpStatus.CONFLICT, "Review case already handled",
				"Case " + id + " can no longer become " + wanted);
	}

}
