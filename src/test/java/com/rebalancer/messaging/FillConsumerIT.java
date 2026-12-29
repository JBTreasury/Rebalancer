package com.rebalancer.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.rebalancer.TestPortfolios;
import com.rebalancer.TestcontainersConfiguration;
import com.rebalancer.fills.v1.FillEvent;
import com.rebalancer.fills.v1.FillSide;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class FillConsumerIT {

	private static final Duration LIMIT = Duration.ofSeconds(30);

	@Autowired
	private KafkaTemplate<String, Object> kafka;

	@Autowired
	private KafkaConnectionDetails connection;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID portfolioId;

	private UUID orderId;

	@BeforeEach
	void createOrder() {
		portfolioId = new TestPortfolios(jdbc).create("100000");
		orderId = UUID.randomUUID();
		jdbc.update("""
				insert into orders (id, client_order_id, portfolio_id, instrument_id, ticker, side, quantity, status, created_at)
				select ?, ?, ?, id, ticker, 'BUY', 100, 'NEW', now() from instrument where ticker = 'TECA'
				""", orderId, orderId.toString(), portfolioId);
	}

	@Test
	void fillsUpdateTheOrderThePositionAndTheCash() throws Exception {
		send(fill("exec-1", "40"));
		await().atMost(LIMIT).untilAsserted(() -> assertThat(orderStatus()).isEqualTo("PARTIALLY_FILLED"));

		send(fill("exec-2", "60"));
		await().atMost(LIMIT).untilAsserted(() -> {
			assertThat(orderStatus()).isEqualTo("FILLED");
			assertThat(positionQuantity()).isEqualByComparingTo("100");
			assertThat(cash()).isEqualByComparingTo("99000");
		});
	}

	@Test
	void aReplayedFillChangesNothing() throws Exception {
		send(fill("exec-1", "40"));
		for (int i = 0; i < 5; i++) {
			send(fill("exec-1", "40"));
		}
		// Same key, same partition: once this last fill is applied, the repeats before it have been handled
		send(fill("exec-2", "10"));

		await().atMost(LIMIT).untilAsserted(() -> {
			assertThat(filledQuantity()).isEqualByComparingTo("50");
			assertThat(positionQuantity()).isEqualByComparingTo("50");
			assertThat(cash()).isEqualByComparingTo("99500");
		});
	}

	@Test
	void anInvalidFillGoesToTheDeadLetterTopicAndDoesNotBlockTheNextOne() throws Exception {
		try (Consumer<String, byte[]> deadLetters = deadLetterConsumer()) {
			send(fill("exec-bad", "-5"));
			send(fill("exec-good", "40"));

			awaitDeadLetter(deadLetters);
			await().atMost(LIMIT).untilAsserted(() -> {
				assertThat(filledQuantity()).isEqualByComparingTo("40");
				assertThat(positionQuantity()).isEqualByComparingTo("40");
			});
		}
	}

	@Test
	void anUnreadableMessageGoesToTheDeadLetterTopicAndDoesNotBlockTheNextOne() throws Exception {
		Map<String, Object> config = Map.of("bootstrap.servers", String.join(",", connection.getBootstrapServers()));
		try (Consumer<String, byte[]> deadLetters = deadLetterConsumer();
				KafkaProducer<String, byte[]> producer = new KafkaProducer<>(config, new StringSerializer(),
						new ByteArraySerializer())) {
			producer.send(new ProducerRecord<>(KafkaTopics.FILLS, portfolioId.toString(), "not avro".getBytes()))
					.get(10, TimeUnit.SECONDS);
			send(fill("exec-good", "40"));

			assertThat(awaitDeadLetter(deadLetters).value()).isEqualTo("not avro".getBytes());
			await().atMost(LIMIT).untilAsserted(() -> assertThat(filledQuantity()).isEqualByComparingTo("40"));
		}
	}

	private void send(FillEvent fill) throws Exception {
		kafka.send(KafkaTopics.FILLS, portfolioId.toString(), fill).get(10, TimeUnit.SECONDS);
	}

	private FillEvent fill(String execId, String quantity) {
		return FillEvent.newBuilder()
				.setExecId(execId + "-" + orderId)
				.setOrderId(orderId.toString())
				.setPortfolioId(portfolioId.toString())
				.setTicker("TECA")
				.setSide(FillSide.BUY)
				.setQuantity(new BigDecimal(quantity).setScale(4))
				.setPrice(new BigDecimal("10.0000"))
				.setOccurredAt(Instant.ofEpochMilli(1_700_000_000_000L))
				.build();
	}

	private Consumer<String, byte[]> deadLetterConsumer() {
		Map<String, Object> config = new HashMap<>();
		config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, connection.getBootstrapServers());
		config.put(ConsumerConfig.GROUP_ID_CONFIG, UUID.randomUUID().toString());
		config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
		Consumer<String, byte[]> consumer = new DefaultKafkaConsumerFactory<>(config, new StringDeserializer(),
				new ByteArrayDeserializer()).createConsumer();
		consumer.subscribe(java.util.List.of(KafkaTopics.FILLS_DLT));
		return consumer;
	}

	private ConsumerRecord<String, byte[]> awaitDeadLetter(Consumer<String, byte[]> consumer) {
		long deadline = System.nanoTime() + LIMIT.toNanos();
		while (System.nanoTime() < deadline) {
			for (ConsumerRecord<String, byte[]> record : consumer.poll(Duration.ofMillis(500))) {
				if (portfolioId.toString().equals(record.key())) {
					return record;
				}
			}
		}
		throw new AssertionError("Nothing arrived on " + KafkaTopics.FILLS_DLT);
	}

	private String orderStatus() {
		return jdbc.queryForObject("select status from orders where id = ?", String.class, orderId);
	}

	private BigDecimal filledQuantity() {
		return jdbc.queryForObject("select filled_quantity from orders where id = ?", BigDecimal.class, orderId);
	}

	private BigDecimal positionQuantity() {
		return jdbc.queryForObject("select coalesce(sum(quantity), 0) from position where portfolio_id = ?",
				BigDecimal.class, portfolioId);
	}

	private BigDecimal cash() {
		return jdbc.queryForObject("select amount from cash_balance where portfolio_id = ?", BigDecimal.class, portfolioId);
	}

}
