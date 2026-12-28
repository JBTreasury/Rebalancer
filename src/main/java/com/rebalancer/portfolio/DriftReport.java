package com.rebalancer.portfolio;

import java.math.BigDecimal;
import java.util.List;

public record DriftReport(BigDecimal totalValue, BigDecimal cashWeight, List<HoldingDrift> holdings) {
}
