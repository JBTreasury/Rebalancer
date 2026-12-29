package com.rebalancer.demo;

import java.util.UUID;

import com.rebalancer.ratelimit.ClickStorm;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lets visitors cause the problems this app is built to survive. */
@RestController
@RequestMapping("/api/v1/demo")
class StormController {

	private final RetryStorm retryStorm;

	private final ClickStorm clickStorm;

	StormController(RetryStorm retryStorm, ClickStorm clickStorm) {
		this.retryStorm = retryStorm;
		this.clickStorm = clickStorm;
	}

	@PostMapping("/retry-storm")
	RetryStorm.Result retryStorm(@Valid @RequestBody RetryStormRequest request) throws Exception {
		return retryStorm.run(request.portfolioId());
	}

	@PostMapping("/click-storm")
	ClickStorm.Result clickStorm() {
		return clickStorm.run();
	}

	record RetryStormRequest(@NotNull UUID portfolioId) {
	}

}
