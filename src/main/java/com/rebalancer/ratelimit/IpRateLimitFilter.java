package com.rebalancer.ratelimit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.rebalancer.ratelimit.RateLimitDecision.Outcome;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

/** Runs before the controllers, so a refused request costs almost nothing. Similar to ASP.NET middleware. */
class IpRateLimitFilter extends OncePerRequestFilter {

	private final IpRateLimiter limiter;

	private final ClientAddress clientAddress;

	private final RateLimitSettings settings;

	IpRateLimitFilter(IpRateLimiter limiter, ClientAddress clientAddress, RateLimitSettings settings) {
		this.limiter = limiter;
		this.clientAddress = clientAddress;
		this.settings = settings;
	}

	/** Pages, images and the health check are free. Everything else counts. */
	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		boolean reads = request.getMethod().equals("GET") || request.getMethod().equals("HEAD");
		// The decoded path, so that "/%61pi" does not slip past
		String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
		return reads && !path.startsWith("/api/") && !path.startsWith("/graphql");
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		RateLimitDecision decision = limiter.check(clientAddress.of(request));
		if (decision.outcome() == Outcome.ALLOWED) {
			chain.doFilter(request, response);
		}
		else if (decision.outcome() == Outcome.REFUSED) {
			refuse(response, HttpStatus.TOO_MANY_REQUESTS, decision, "Limit: %d requests every %d seconds"
					.formatted(settings.requests(), settings.window().toSeconds()));
		}
		else {
			refuse(response, HttpStatus.FORBIDDEN, decision, "This address is blocked for a while after too many requests");
		}
	}

	// Written by hand because the exception handler only covers errors thrown by controllers
	private static void refuse(HttpServletResponse response, HttpStatus status, RateLimitDecision decision, String detail)
			throws IOException {
		response.setStatus(status.value());
		response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(1, decision.retryAfter().toSeconds())));
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8);
		response.getWriter().write("""
				{"title":"%s","status":%d,"detail":"%s"}""".formatted(status.getReasonPhrase(), status.value(), detail));
	}

}
