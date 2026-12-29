package com.rebalancer.orders;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.rebalancer.messaging.AvroTrustedClasses;
import com.rebalancer.orders.v1.OrderEvent;
import com.rebalancer.orders.v1.OrderSide;
import org.apache.avro.Schema;
import org.apache.avro.SchemaCompatibility;
import org.apache.avro.SchemaCompatibility.SchemaCompatibilityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class OrderEventSchemaTest {

	private static final Schema V1 = OrderEvent.getClassSchema();

	@BeforeAll
	static void trustOwnClasses() {
		AvroTrustedClasses.register();
	}

	@Test
	void survivesARoundTripThroughBytes() throws Exception {
		OrderEvent event = OrderEvent.newBuilder()
				.setEventId(UUID.randomUUID().toString())
				.setOrderId(UUID.randomUUID().toString())
				.setPortfolioId(UUID.randomUUID().toString())
				.setTicker("TECA")
				.setSide(OrderSide.BUY)
				.setQuantity(new BigDecimal("120.0000"))
				.setStatus("NEW")
				.setOccurredAt(Instant.ofEpochMilli(1_700_000_000_000L))
				.build();

		assertThat(OrderEvent.fromByteBuffer(event.toByteBuffer())).isEqualTo(event);
	}

	@Test
	void aNewOptionalFieldIsBackwardCompatible() {
		assertThat(newReaderCanReadOldData("""
				{"name": "note", "type": ["null", "string"], "default": null}""")).isTrue();
	}

	@Test
	void aNewRequiredFieldIsNot() {
		assertThat(newReaderCanReadOldData("""
				{"name": "note", "type": "string"}""")).isFalse();
	}

	private static boolean newReaderCanReadOldData(String extraField) {
		String json = V1.toString();
		int endOfFields = json.lastIndexOf(']');
		Schema v2 = new Schema.Parser().parse(
				json.substring(0, endOfFields) + "," + extraField + json.substring(endOfFields));
		return SchemaCompatibility.checkReaderWriterCompatibility(v2, V1)
				.getType() == SchemaCompatibilityType.COMPATIBLE;
	}

}
