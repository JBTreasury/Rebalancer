package com.rebalancer.market;

/** The simulated clock. Only trading hours exist: 16:00 is followed by 09:30 the next day. */
class MarketClock {

	private static final int OPENING_MINUTE = 9 * 60 + 30;

	static final int MINUTES_PER_DAY = 390;

	private long minutesElapsed;

	MarketClock() {
		this(0);
	}

	MarketClock(long minutesElapsed) {
		this.minutesElapsed = minutesElapsed;
	}

	void advance(int minutes) {
		minutesElapsed += minutes;
	}

	long minutesElapsed() {
		return minutesElapsed;
	}

	MarketTime now() {
		int day = (int) (minutesElapsed / MINUTES_PER_DAY) + 1;
		int minuteOfDay = OPENING_MINUTE + (int) (minutesElapsed % MINUTES_PER_DAY);
		return new MarketTime(day, "%02d:%02d".formatted(minuteOfDay / 60, minuteOfDay % 60));
	}

}
