package com.rebalancer.rebalance;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import com.rebalancer.common.Side;
import com.rebalancer.compliance.ComplianceOutcome;
import com.rebalancer.compliance.ComplianceService;
import com.rebalancer.compliance.ProposedPortfolio;
import com.rebalancer.orders.NewOrder;
import com.rebalancer.orders.OrderService;
import com.rebalancer.orders.OrderView;
import com.rebalancer.portfolio.PortfolioSnapshot;
import com.rebalancer.portfolio.PortfolioSnapshots;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProposalService {

	private final PortfolioSnapshots snapshots;

	private final Rebalancer rebalancer;

	private final ComplianceService compliance;

	private final ProposalRepository proposals;

	private final OrderService orders;

	ProposalService(PortfolioSnapshots snapshots, Rebalancer rebalancer, ComplianceService compliance,
			ProposalRepository proposals, OrderService orders) {
		this.snapshots = snapshots;
		this.rebalancer = rebalancer;
		this.compliance = compliance;
		this.proposals = proposals;
		this.orders = orders;
	}

	@Transactional
	public ProposalView propose(UUID portfolioId) {
		PortfolioSnapshot portfolio = snapshots.of(portfolioId);
		List<ProposedTrade> trades = rebalancer.propose(portfolio);
		if (trades.isEmpty()) {
			throw new ProposalConflictException("The portfolio is inside its 2% band, so there is nothing to trade");
		}
		List<ComplianceOutcome> outcomes = compliance.check(afterTrades(portfolio, trades));

		// Flushed first, because the database allows only one open proposal per portfolio
		proposals.findByPortfolioIdAndStatus(portfolioId, ProposalStatus.PROPOSED).ifPresent(open -> {
			open.moveTo(ProposalStatus.EXPIRED);
			proposals.saveAndFlush(open);
		});
		return view(proposals.save(new RebalanceProposal(portfolioId, trades, outcomes)));
	}

	/** Turns a proposal into orders. The caller makes sure a repeated request does not run this twice. */
	@Transactional
	public ApprovalView approve(UUID proposalId) {
		RebalanceProposal proposal = load(proposalId);
		proposal.moveTo(ProposalStatus.APPROVED);

		// Prices and the restricted list may have changed since the proposal was made (ADR-003)
		List<ProposedTrade> trades = List.copyOf(proposal.getTrades());
		List<ComplianceOutcome> outcomes = compliance
				.check(afterTrades(snapshots.of(proposal.getPortfolioId()), trades));
		if (!compliance.allPassed(outcomes)) {
			throw new ProposalConflictException("Blocked by compliance: " + outcomes.stream()
					.filter(outcome -> outcome.status() != ComplianceOutcome.Status.PASSED)
					.map(outcome -> outcome.rule() + " (" + outcome.detail() + ")")
					.collect(Collectors.joining("; ")));
		}

		List<OrderView> created = orders.create(trades.stream()
				.map(trade -> new NewOrder(proposalId + ":" + trade.ticker(), proposal.getPortfolioId(),
						trade.instrumentId(), trade.ticker(), trade.side(), trade.quantity()))
				.toList());
		return new ApprovalView(proposalId, proposal.getStatus(), created);
	}

	@Transactional
	public ProposalView reject(UUID proposalId) {
		RebalanceProposal proposal = load(proposalId);
		proposal.moveTo(ProposalStatus.REJECTED);
		return view(proposal);
	}

	@Transactional(readOnly = true)
	public ProposalView find(UUID proposalId) {
		return view(load(proposalId));
	}

	/** The proposal waiting for a decision in each portfolio that has one. */
	@Transactional(readOnly = true)
	public Map<UUID, ProposalView> open(Collection<UUID> portfolioIds) {
		return proposals.findByPortfolioIdInAndStatus(portfolioIds, ProposalStatus.PROPOSED).stream()
				.collect(Collectors.toMap(RebalanceProposal::getPortfolioId, this::view));
	}

	/** The most recently approved proposal of a portfolio. */
	@Transactional(readOnly = true)
	public Optional<UUID> latestApproved(UUID portfolioId) {
		return proposals.findFirstByPortfolioIdAndStatusOrderByCreatedAtDesc(portfolioId, ProposalStatus.APPROVED)
				.map(RebalanceProposal::getId);
	}

	private RebalanceProposal load(UUID proposalId) {
		return proposals.findById(proposalId).orElseThrow(() -> new ProposalNotFoundException(proposalId));
	}

	private ProposalView view(RebalanceProposal proposal) {
		// Copied while the transaction is open, because the lists load lazily
		List<ComplianceOutcome> outcomes = List.copyOf(proposal.getCompliance());
		boolean approvable = proposal.getStatus() == ProposalStatus.PROPOSED && compliance.allPassed(outcomes);
		return new ProposalView(proposal.getId(), proposal.getPortfolioId(), proposal.getStatus(),
				proposal.getCreatedAt(), List.copyOf(proposal.getTrades()), outcomes, approvable);
	}

	private static ProposedPortfolio afterTrades(PortfolioSnapshot portfolio, List<ProposedTrade> trades) {
		Map<UUID, BigDecimal> changes = trades.stream().collect(Collectors.toMap(ProposedTrade::instrumentId,
				trade -> trade.side() == Side.BUY ? trade.quantity() : trade.quantity().negate()));
		List<ProposedPortfolio.Holding> holdings = portfolio.lines().stream()
				.map(line -> {
					BigDecimal quantity = line.quantity()
							.add(changes.getOrDefault(line.instrument().id(), BigDecimal.ZERO));
					return new ProposedPortfolio.Holding(line.instrument().ticker(), line.instrument().issuerId(),
							line.instrument().issuerLimitExempt(), quantity.multiply(line.instrument().price()));
				})
				.toList();
		// Trading swaps cash for holdings at the same price, so the total does not change
		return new ProposedPortfolio(portfolio.totalValue(), holdings,
				trades.stream().map(ProposedTrade::ticker).toList());
	}

}
