package com.rebalancer.history;

import java.math.BigDecimal;

/** What a portfolio was worth at one moment of the simulated market. */
public record ValuePoint(int day, String time, BigDecimal value) {
}
