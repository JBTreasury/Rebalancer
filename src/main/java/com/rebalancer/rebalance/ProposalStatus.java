package com.rebalancer.rebalance;

public enum ProposalStatus {

	PROPOSED, APPROVED, REJECTED,

	/** Replaced by a newer proposal for the same portfolio. */
	EXPIRED

}
