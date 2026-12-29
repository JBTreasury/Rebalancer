package com.rebalancer.messaging;

/** A message that will never succeed, so it skips the retries and goes straight to the dead-letter topic. */
public class InvalidEventException extends RuntimeException {

	public InvalidEventException(String message) {
		super(message);
	}

}
