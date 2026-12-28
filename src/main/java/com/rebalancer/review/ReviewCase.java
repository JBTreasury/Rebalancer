package com.rebalancer.review;

import java.time.Instant;
import java.util.UUID;

/** One problem in the inbox, however many times it happened. */
public record ReviewCase(UUID id, ReviewType type, String subject, String detail, ReviewStatus status, int count,
		Instant firstSeen, Instant lastSeen) {

	/** Reserved for documentation (RFC 5737), so it belongs to nobody. The click storm uses it. */
	private static final String DOCUMENTATION_RANGE = "203.0.113.";

	/** The subject as anyone may see it. An IP address can identify a person, and the demo is public. */
	public String publicSubject() {
		return publicSubject(type, subject);
	}

	public boolean simulated() {
		return subject.startsWith(DOCUMENTATION_RANGE);
	}

	static String publicSubject(ReviewType type, String subject) {
		if (type != ReviewType.IP_BLOCKED || subject.startsWith(DOCUMENTATION_RANGE)) {
			return subject;
		}
		if (subject.contains(":")) {
			String[] parts = subject.split(":");
			return parts.length < 2 ? "x" : parts[0] + ":" + parts[1] + ":x";
		}
		String[] parts = subject.split("\\.");
		return parts.length < 4 ? "x" : parts[0] + "." + parts[1] + ".x.x";
	}

}
