package com.rebalancer.market;

/** A moment in the simulated market, such as day 2 at 10:15. */
public record MarketTime(int day, String time) {
}
