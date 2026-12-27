package com.rebalancer.portfolio;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DriftController.class)
class DriftControllerTest {

	private static final UUID PORTFOLIO_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private DriftService driftService;

	@Test
	void returnsDriftForAKnownPortfolio() throws Exception {
		given(driftService.driftFor(PORTFOLIO_ID)).willReturn(new DriftReport(
				new BigDecimal("10000"),
				new BigDecimal("0.05"),
				List.of(new HoldingDrift("AAA", new BigDecimal("0.12"), new BigDecimal("0.10"), new BigDecimal("0.02")))));

		mvc.perform(get("/api/v1/portfolios/{id}/drift", PORTFOLIO_ID))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.totalValue").value(10000))
				.andExpect(jsonPath("$.cashWeight").value(0.05))
				.andExpect(jsonPath("$.holdings.length()").value(1))
				.andExpect(jsonPath("$.holdings[0].ticker").value("AAA"))
				.andExpect(jsonPath("$.holdings[0].actualWeight").value(0.12))
				.andExpect(jsonPath("$.holdings[0].targetWeight").value(0.10))
				.andExpect(jsonPath("$.holdings[0].drift").value(0.02));
	}

	@Test
	void returnsProblemDetailForAnUnknownPortfolio() throws Exception {
		given(driftService.driftFor(PORTFOLIO_ID)).willThrow(new PortfolioNotFoundException(PORTFOLIO_ID));

		mvc.perform(get("/api/v1/portfolios/{id}/drift", PORTFOLIO_ID))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.title").value("Portfolio not found"))
				.andExpect(jsonPath("$.detail").value("No portfolio with id " + PORTFOLIO_ID));
	}

}
