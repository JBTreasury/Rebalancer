package com.rebalancer.rebalance;

import java.util.List;
import java.util.UUID;

import com.rebalancer.orders.OrderView;

/** The result of approving a proposal: the orders it created. */
public record ApprovalView(UUID proposalId, ProposalStatus status, List<OrderView> orders) {
}
