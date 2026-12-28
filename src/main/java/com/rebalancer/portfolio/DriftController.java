package com.rebalancer.portfolio;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/portfolios")
class DriftController {

	private final DriftService driftService;

	DriftController(DriftService driftService) {
		this.driftService = driftService;
	}

	@GetMapping("/{id}/drift")
	DriftReport drift(@PathVariable UUID id) {
		return driftService.driftFor(id);
	}

	@ExceptionHandler
	ProblemDetail handleNotFound(PortfolioNotFoundException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
		problem.setTitle("Portfolio not found");
		return problem;
	}

}
