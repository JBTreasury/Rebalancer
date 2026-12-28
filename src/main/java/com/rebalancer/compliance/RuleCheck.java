package com.rebalancer.compliance;

record RuleCheck(boolean passed, String detail) {

	static RuleCheck pass(String detail) {
		return new RuleCheck(true, detail);
	}

	static RuleCheck fail(String detail) {
		return new RuleCheck(false, detail);
	}

}
