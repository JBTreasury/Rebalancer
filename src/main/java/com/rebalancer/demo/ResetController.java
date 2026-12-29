package com.rebalancer.demo;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ResetController {

	private final DemoResetService demo;

	private final String adminKey;

	ResetController(DemoResetService demo, @Value("${demo.admin-key}") String adminKey) {
		this.demo = demo;
		this.adminKey = adminKey;
	}

	@PostMapping("/api/v1/demo/reset")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void reset(@RequestHeader(name = "X-Admin-Key", defaultValue = "") String key) {
		// With no key configured, nobody can reset. isEqual takes the same time however much of the key is right.
		if (adminKey.isBlank() || !MessageDigest.isEqual(adminKey.getBytes(StandardCharsets.UTF_8),
				key.getBytes(StandardCharsets.UTF_8))) {
			throw new AdminKeyException();
		}
		demo.reset();
	}

}
