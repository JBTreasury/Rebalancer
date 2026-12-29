package com.rebalancer.messaging;

import org.apache.avro.util.ClassSecurityValidator;
import org.springframework.context.annotation.Configuration;

/**
 * Avro refuses to load classes named in a message's schema unless they are trusted, so a malicious
 * message cannot create arbitrary objects. This trusts our own generated event classes and nothing else.
 */
@Configuration
public class AvroTrustedClasses {

	private static final String OWN_PACKAGES = "com.rebalancer.";

	static {
		register();
	}

	/** Runs by itself in the app. Plain unit tests, which start no Spring, call it directly. */
	public static void register() {
		ClassSecurityValidator.setGlobal(ClassSecurityValidator.composite(
				ClassSecurityValidator.DEFAULT,
				type -> type.getName().startsWith(OWN_PACKAGES)));
	}

}
