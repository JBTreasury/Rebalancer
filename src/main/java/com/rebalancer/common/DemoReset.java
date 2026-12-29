package com.rebalancer.common;

/**
 * Asks every module to restore its own tables, because no module may touch another's (ADR-001).
 * Listeners run in one transaction, in the order below: rows go before the rows they refer to.
 */
public record DemoReset() {

	public static final int RECORDS = 1;

	public static final int PORTFOLIOS = 2;

	public static final int INSTRUMENTS = 3;

	public static final int MARKET = 4;

}
