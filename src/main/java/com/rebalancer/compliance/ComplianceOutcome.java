package com.rebalancer.compliance;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** The result of one rule, stored with the proposal it was checked for. */
@Embeddable
public record ComplianceOutcome(String rule, @Enumerated(EnumType.STRING) Status status, String detail) {

	public enum Status {

		PASSED, FAILED,

		/** The rule could not run. Blocks approval just like a failure (ADR-003). */
		NOT_CHECKED

	}

}
