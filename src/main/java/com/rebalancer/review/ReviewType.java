package com.rebalancer.review;

/** What the inbox collects. The likely cause helps the person reading it decide what to do. */
public enum ReviewType {

	DUPLICATE_REQUEST(Severity.LOW, "A client retried after a slow or lost response. The repeats were ignored."),

	DUPLICATE_FILL(Severity.LOW, "The broker or Kafka delivered a fill again. The repeats were ignored."),

	KEY_REUSED(Severity.HIGH, "A client bug: one idempotency key was used for two different requests."),

	IP_BLOCKED(Severity.HIGH, "A script or a misconfigured client sent far too many requests.");

	private final Severity severity;

	private final String likelyCause;

	ReviewType(Severity severity, String likelyCause) {
		this.severity = severity;
		this.likelyCause = likelyCause;
	}

	public Severity severity() {
		return severity;
	}

	public String likelyCause() {
		return likelyCause;
	}

}
