package com.rebalancer.demo;

import java.util.UUID;

import com.rebalancer.common.ApiException;
import com.rebalancer.orders.FillReplay;
import com.rebalancer.orders.OrderService;
import com.rebalancer.rebalance.ProposalApprovals;
import com.rebalancer.rebalance.ProposalService;
import org.springframework.stereotype.Component;

/** Repeats a portfolio's last approval and last fill, to show that neither is applied twice. */
@Component
class RetryStorm {

	private static final int TIMES = 5;

	private final ProposalService proposals;

	private final ProposalApprovals approvals;

	private final OrderService orders;

	private final FillReplay fills;

	RetryStorm(ProposalService proposals, ProposalApprovals approvals, OrderService orders, FillReplay fills) {
		this.proposals = proposals;
		this.approvals = approvals;
		this.orders = orders;
		this.fills = fills;
	}

	Result run(UUID portfolioId) throws Exception {
		UUID proposalId = proposals.latestApproved(portfolioId).orElseThrow(NothingToRepeatException::new);
		int before = orders.count(portfolioId);
		if (!fills.resendLatest(portfolioId, TIMES)) {
			throw new NothingToRepeatException();
		}
		for (int i = 0; i < TIMES; i++) {
			repeatApproval(proposalId);
		}
		return new Result(TIMES, TIMES, orders.count(portfolioId) - before);
	}

	private void repeatApproval(UUID proposalId) {
		try {
			// The dashboard uses this key and sends no comment, so this is the same request again
			approvals.approve("approve-" + proposalId, proposalId, null);
		}
		catch (ApiException refused) {
			// Approved with another key, outside the dashboard. The repeat is refused, which is just as safe.
		}
	}

	record Result(int approvalsSent, int fillsSent, int newOrders) {
	}

}
