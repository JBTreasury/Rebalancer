package com.rebalancer.messaging;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

/**
 * What every listener does when a message fails: try three more times, then move the message to
 * "{topic}-dlt" and continue. Waiting in place keeps the messages behind it in order (ADR-002).
 */
@Configuration
class KafkaErrorHandling {

	@Bean
	DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, Object> avroTemplate,
			ProducerFactory<String, Object> producerFactory) {
		// A message that could not be read is still raw bytes, so it needs a sender without Avro
		Map<Class<?>, KafkaOperations<?, ?>> templates = new LinkedHashMap<>();
		templates.put(byte[].class, bytesTemplate(producerFactory));
		templates.put(Object.class, avroTemplate);

		ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(3);
		backOff.setInitialInterval(200);
		backOff.setMultiplier(3);

		DefaultErrorHandler handler = new DefaultErrorHandler(new DeadLetterPublishingRecoverer(templates), backOff);
		handler.addNotRetryableExceptions(InvalidEventException.class);
		return handler;
	}

	private static KafkaTemplate<String, byte[]> bytesTemplate(ProducerFactory<String, Object> producerFactory) {
		Map<String, Object> config = new HashMap<>(producerFactory.getConfigurationProperties());
		config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
		return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(config));
	}

}
