package com.rebalancer.history;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.rebalancer.market.MarketSimulation;
import com.rebalancer.market.MarketTime;
import com.rebalancer.portfolio.PortfolioOverviews;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Remembers what each portfolio was worth, for the dashboard chart. */
@Service
public class ValueHistory {

	/** One trading day at normal speed. */
	static final int POINTS_KEPT = 390;

	private final PortfolioOverviews overviews;

	private final MarketSimulation market;

	private final JdbcTemplate jdbc;

	private final NamedParameterJdbcTemplate namedJdbc;

	ValueHistory(PortfolioOverviews overviews, MarketSimulation market, JdbcTemplate jdbc) {
		this.overviews = overviews;
		this.market = market;
		this.jdbc = jdbc;
		this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
	}

	@Transactional
	public void record() {
		MarketTime now = market.now();
		jdbc.batchUpdate("insert into portfolio_value (portfolio_id, market_day, market_time, value) values (?, ?, ?, ?)",
				overviews.all().stream()
						.map(overview -> new Object[] { overview.snapshot().portfolioId(), now.day(), now.time(),
								overview.drift().totalValue() })
						.toList());
	}

	/** Deletes points too old to show, so the table never grows without limit. */
	@Transactional
	public void trim() {
		jdbc.update("""
				delete from portfolio_value where id in (
					select id from (
						select id, row_number() over (partition by portfolio_id order by id desc) as age
						from portfolio_value) ranked
					where age > ?)
				""", POINTS_KEPT);
	}

	@Transactional(readOnly = true)
	public Map<UUID, List<ValuePoint>> recent(Collection<UUID> portfolioIds) {
		Map<UUID, List<ValuePoint>> history = new HashMap<>();
		if (portfolioIds.isEmpty()) {
			return history;
		}
		namedJdbc.query("""
				select portfolio_id, market_day, market_time, value from (
					select *, row_number() over (partition by portfolio_id order by id desc) as age
					from portfolio_value where portfolio_id in (:ids)) ranked
				where age <= :limit order by id
				""", Map.of("ids", portfolioIds, "limit", POINTS_KEPT),
				row -> {
					history.computeIfAbsent(row.getObject("portfolio_id", UUID.class), id -> new ArrayList<>())
							.add(new ValuePoint(row.getInt("market_day"), row.getString("market_time"),
									row.getBigDecimal("value")));
				});
		return history;
	}

}
