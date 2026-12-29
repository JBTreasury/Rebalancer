package com.rebalancer.market;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MarketClockTest {

	private final MarketClock clock = new MarketClock();

	@Test
	void opensAtHalfPastNineOnDayOne() {
		assertThat(clock.now()).isEqualTo(new MarketTime(1, "09:30"));
	}

	@Test
	void aTradingDayLasts390MinutesThenTheNextDayOpens() {
		clock.advance(389);
		assertThat(clock.now()).isEqualTo(new MarketTime(1, "15:59"));

		clock.advance(1);
		assertThat(clock.now()).isEqualTo(new MarketTime(2, "09:30"));
	}

}
