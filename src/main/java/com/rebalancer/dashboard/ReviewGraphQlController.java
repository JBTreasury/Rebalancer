package com.rebalancer.dashboard;

import java.util.List;
import java.util.UUID;

import com.rebalancer.review.ReviewCase;
import com.rebalancer.review.ReviewInbox;
import com.rebalancer.review.ReviewStatus;
import com.rebalancer.review.ReviewType;
import com.rebalancer.review.Severity;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

@Controller
class ReviewGraphQlController {

	private final ReviewInbox inbox;

	ReviewGraphQlController(ReviewInbox inbox) {
		this.inbox = inbox;
	}

	@QueryMapping
	List<ReviewCaseNode> reviewCases() {
		return inbox.latest().stream().map(ReviewCaseNode::from).toList();
	}

	record ReviewCaseNode(UUID id, ReviewType type, Severity severity, String subject, String detail, String likelyCause,
			ReviewStatus status, int count, String firstSeen, String lastSeen, boolean canUnblock) {

		static ReviewCaseNode from(ReviewCase found) {
			return new ReviewCaseNode(found.id(), found.type(), found.type().severity(), found.publicSubject(),
					found.detail(), found.type().likelyCause(), found.status(), found.count(),
					found.firstSeen().toString(), found.lastSeen().toString(), found.type() == ReviewType.IP_BLOCKED
							&& found.simulated() && found.status() != ReviewStatus.RESOLVED);
		}

	}

}
