package com.rebalancer.idempotency;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.function.Supplier;

import com.rebalancer.review.ReviewSignal;
import com.rebalancer.review.ReviewType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Runs an action once per key and repeats the stored response after that. */
@Service
public class IdempotentRequests {

	private final JdbcTemplate jdbc;

	private final JsonMapper json;

	private final ApplicationEventPublisher events;

	IdempotentRequests(JdbcTemplate jdbc, JsonMapper json, ApplicationEventPublisher events) {
		this.jdbc = jdbc;
		this.json = json;
		this.events = events;
	}

	/**
	 * The key, the action's changes and the stored response are saved in one transaction. If the action
	 * fails, everything rolls back, including the key, so the caller can safely try again.
	 */
	@Transactional
	public <T> T once(String key, Object request, Class<T> responseType, Supplier<T> action) {
		String hash = hash(json.writeValueAsString(request));

		// The database decides who is first. If another request with this key is still running, this insert
		// waits for it to finish. Checking first and inserting after would let two requests through.
		int inserted = jdbc.update("""
				insert into idempotency_record (idempotency_key, request_hash) values (?, ?)
				on conflict (idempotency_key) do nothing
				""", key, hash);
		if (inserted == 1) {
			T response = action.get();
			jdbc.update("update idempotency_record set response = ? where idempotency_key = ?",
					json.writeValueAsString(response), key);
			return response;
		}

		Map<String, Object> stored = jdbc.queryForMap(
				"select request_hash, response from idempotency_record where idempotency_key = ?", key);
		if (!hash.equals(stored.get("request_hash"))) {
			events.publishEvent(new ReviewSignal(ReviewType.KEY_REUSED, key, "The second request was different, so it was refused"));
			throw new IdempotencyKeyReusedException(key);
		}
		events.publishEvent(new ReviewSignal(ReviewType.DUPLICATE_REQUEST, key, "The stored response was returned again"));
		return json.readValue((String) stored.get("response"), responseType);
	}

	private static String hash(String text) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException impossible) {
			throw new IllegalStateException("Every Java runtime provides SHA-256", impossible);
		}
	}

}
