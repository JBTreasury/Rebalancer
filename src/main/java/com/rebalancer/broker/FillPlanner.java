package com.rebalancer.broker;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import com.rebalancer.common.Side;
import org.springframework.stereotype.Component;

/**
 * Decides how the pretend broker fills an order: in one to three parts, at slightly worse prices than
 * the market. The order id seeds the randomness, so an order received twice gets the same execution ids,
 * and the consumers recognise the repeats.
 */
@Component
class FillPlanner {

	private static final int MAX_PARTS = 3;

	/** At most 0.05% worse than the market price. */
	private static final double MAX_SLIPPAGE = 0.0005;

	List<PlannedFill> plan(UUID orderId, Side side, BigDecimal quantity, int lotSize, BigDecimal marketPrice) {
		Random random = new Random(orderId.getMostSignificantBits() ^ orderId.getLeastSignificantBits());
		BigDecimal lot = BigDecimal.valueOf(lotSize);
		BigDecimal remaining = quantity;
		int parts = 1 + random.nextInt(MAX_PARTS);

		List<PlannedFill> fills = new ArrayList<>();
		for (int part = 1; part <= parts && remaining.signum() > 0; part++) {
			// The last part takes whatever is left, so the parts always add up
			BigDecimal size = part == parts ? remaining : someOf(remaining, lot, random);
			fills.add(new PlannedFill(execId(orderId, part), size, slip(marketPrice, side, random)));
			remaining = remaining.subtract(size);
		}
		return fills;
	}

	private static BigDecimal someOf(BigDecimal remaining, BigDecimal lot, Random random) {
		BigDecimal share = BigDecimal.valueOf(0.3 + 0.4 * random.nextDouble());
		BigDecimal wholeLots = remaining.multiply(share).divide(lot, 0, RoundingMode.DOWN).multiply(lot);
		return wholeLots.max(lot).min(remaining);
	}

	private static BigDecimal slip(BigDecimal price, Side side, Random random) {
		double slippage = random.nextDouble() * MAX_SLIPPAGE;
		// Buyers pay a little more and sellers receive a little less
		double factor = side == Side.BUY ? 1 + slippage : 1 - slippage;
		return price.multiply(BigDecimal.valueOf(factor)).setScale(4, RoundingMode.HALF_UP);
	}

	private static String execId(UUID orderId, int part) {
		return UUID.nameUUIDFromBytes((orderId + ":" + part).getBytes(StandardCharsets.UTF_8)).toString();
	}

}
