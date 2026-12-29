package com.rebalancer.market;

public enum MarketEvent {

	/** Technology stocks drop 8% at once. */
	TECH_SELL_OFF,

	/** Over two minutes, stocks fall about 28% while gold and Treasuries rise. */
	RECESSION,

	/** A fast-growing technology stock starts trading, and the Growth model wants some. */
	TECH_IPO

}
