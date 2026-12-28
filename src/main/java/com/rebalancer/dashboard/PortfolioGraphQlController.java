package com.rebalancer.dashboard;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import com.rebalancer.history.ValueHistory;
import com.rebalancer.history.ValuePoint;
import com.rebalancer.orders.OrderService;
import com.rebalancer.orders.OrderView;
import com.rebalancer.portfolio.PortfolioNotFoundException;
import com.rebalancer.portfolio.PortfolioOverviews;
import com.rebalancer.rebalance.ProposalService;
import com.rebalancer.rebalance.ProposalView;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * Answers portfolio queries. Each {@code @BatchMapping} method runs once for all portfolios in the
 * response, and only if the query asks for that field.
 */
@Controller
class PortfolioGraphQlController {

	private final PortfolioOverviews overviews;

	private final ValueHistory history;

	private final OrderService orders;

	private final ProposalService proposals;

	PortfolioGraphQlController(PortfolioOverviews overviews, ValueHistory history, OrderService orders,
			ProposalService proposals) {
		this.overviews = overviews;
		this.history = history;
		this.orders = orders;
		this.proposals = proposals;
	}

	@QueryMapping
	List<PortfolioNode> portfolios() {
		return overviews.all().stream().map(PortfolioNode::from).toList();
	}

	@QueryMapping
	PortfolioNode portfolio(@Argument UUID id) {
		return overviews.find(id).map(PortfolioNode::from).orElseThrow(() -> new PortfolioNotFoundException(id));
	}

	@BatchMapping(typeName = "Portfolio")
	Map<PortfolioNode, List<ValuePoint>> valueHistory(List<PortfolioNode> portfolios) {
		return load(portfolios, history::recent, List.of());
	}

	@BatchMapping(typeName = "Portfolio")
	Map<PortfolioNode, List<OrderView>> orders(List<PortfolioNode> portfolios) {
		return load(portfolios, orders::recent, List.of());
	}

	@BatchMapping(typeName = "Portfolio")
	Map<PortfolioNode, ProposalView> openProposal(List<PortfolioNode> portfolios) {
		return load(portfolios, proposals::open, null);
	}

	private static <T> Map<PortfolioNode, T> load(List<PortfolioNode> portfolios,
			Function<Collection<UUID>, Map<UUID, T>> loader, T whenMissing) {
		Map<UUID, T> byId = loader.apply(portfolios.stream().map(PortfolioNode::id).toList());
		Map<PortfolioNode, T> result = new HashMap<>();
		portfolios.forEach(portfolio -> result.put(portfolio, byId.getOrDefault(portfolio.id(), whenMissing)));
		return result;
	}

}
