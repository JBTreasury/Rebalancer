package com.rebalancer.dashboard;

import graphql.analysis.MaxQueryDepthInstrumentation;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class GraphQlLimits {

	/** Refuses deeply nested queries before running them. The dashboard needs 3 levels; tools need about 13. */
	@Bean
	MaxQueryDepthInstrumentation maxQueryDepth() {
		return new MaxQueryDepthInstrumentation(15);
	}

}
