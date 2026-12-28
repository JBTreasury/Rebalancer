package com.rebalancer.compliance;

import java.util.Set;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class ComplianceConfiguration {

	// A @Bean method instead of @Component, because Spring cannot guess where the list comes from.
	// The list is read on every check, so a change applies at once.
	@Bean
	RestrictedListRule restrictedListRule(JdbcTemplate jdbc) {
		return new RestrictedListRule(
				() -> Set.copyOf(jdbc.queryForList("select ticker from restricted_ticker", String.class)));
	}

}
