package com.rebalancer.review;

/** Something a person may want to look at. Any module can publish one as a Spring event. */
public record ReviewSignal(ReviewType type, String subject, String detail) {

	private static final int MAX_SUBJECT = 200;

	public ReviewSignal {
		// Clients choose their own idempotency keys, so the length cannot be trusted
		if (subject.length() > MAX_SUBJECT) {
			subject = subject.substring(0, MAX_SUBJECT);
		}
	}

}
