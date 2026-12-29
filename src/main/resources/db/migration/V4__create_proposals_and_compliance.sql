CREATE TABLE rebalance_proposal (
    id           UUID PRIMARY KEY,
    portfolio_id UUID        NOT NULL REFERENCES portfolio (id),
    status       TEXT        NOT NULL CHECK (status IN ('PROPOSED', 'APPROVED', 'REJECTED', 'EXPIRED')),
    created_at   TIMESTAMPTZ NOT NULL,
    version      BIGINT      NOT NULL DEFAULT 0
);

-- A portfolio can have many old proposals but only one open one
CREATE UNIQUE INDEX uq_open_proposal_per_portfolio ON rebalance_proposal (portfolio_id) WHERE status = 'PROPOSED';

CREATE TABLE proposed_trade (
    proposal_id   UUID           NOT NULL REFERENCES rebalance_proposal (id),
    instrument_id UUID           NOT NULL REFERENCES instrument (id),
    ticker        TEXT           NOT NULL,
    side          TEXT           NOT NULL CHECK (side IN ('BUY', 'SELL')),
    quantity      NUMERIC(19, 4) NOT NULL CHECK (quantity > 0),
    price         NUMERIC(19, 4) NOT NULL CHECK (price > 0),
    PRIMARY KEY (proposal_id, instrument_id)
);

CREATE TABLE compliance_result (
    proposal_id UUID NOT NULL REFERENCES rebalance_proposal (id),
    rule        TEXT NOT NULL,
    status      TEXT NOT NULL CHECK (status IN ('PASSED', 'FAILED', 'NOT_CHECKED')),
    detail      TEXT NOT NULL,
    PRIMARY KEY (proposal_id, rule)
);

CREATE TABLE restricted_ticker (
    ticker TEXT PRIMARY KEY,
    reason TEXT NOT NULL
);

INSERT INTO restricted_ticker (ticker, reason)
VALUES ('ENEJ', 'Demo: the firm may hold confidential information about this company');
