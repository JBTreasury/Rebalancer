package com.rebalancer.broker;

import java.math.BigDecimal;

record PlannedFill(String execId, BigDecimal quantity, BigDecimal price) {
}
