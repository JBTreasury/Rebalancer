-- Something a portfolio can hold: a stock, the gold fund or the Treasury fund.
CREATE TABLE instrument (
    id                  UUID PRIMARY KEY,
    ticker              TEXT    NOT NULL UNIQUE,
    name                TEXT    NOT NULL,
    issuer_id           UUID    NOT NULL,
    sector              TEXT    NOT NULL,
    lot_size            INTEGER NOT NULL CHECK (lot_size > 0),
    -- True only for the Treasury fund (ADR-003)
    issuer_limit_exempt BOOLEAN NOT NULL DEFAULT FALSE
);

-- Latest price only. Separate from instrument because it changes every second.
CREATE TABLE instrument_price (
    instrument_id UUID PRIMARY KEY REFERENCES instrument (id),
    price         NUMERIC(19, 4) NOT NULL CHECK (price > 0),
    updated_at    TIMESTAMPTZ    NOT NULL
);

-- A target mix, such as Growth or Defensive.
CREATE TABLE model (
    id   UUID PRIMARY KEY,
    name TEXT NOT NULL UNIQUE
);

-- Weights are fractions: 0.05 is 5%. Whatever a model leaves unassigned is its cash target.
CREATE TABLE model_weight (
    model_id      UUID          NOT NULL REFERENCES model (id),
    instrument_id UUID          NOT NULL REFERENCES instrument (id),
    target_weight NUMERIC(7, 6) NOT NULL CHECK (target_weight >= 0 AND target_weight <= 1),
    PRIMARY KEY (model_id, instrument_id)
);

CREATE TABLE portfolio (
    id       UUID PRIMARY KEY,
    name     TEXT NOT NULL UNIQUE,
    model_id UUID NOT NULL REFERENCES model (id)
);

-- version supports optimistic locking: an update based on stale data fails.
CREATE TABLE position (
    id            UUID PRIMARY KEY,
    portfolio_id  UUID           NOT NULL REFERENCES portfolio (id),
    instrument_id UUID           NOT NULL REFERENCES instrument (id),
    quantity      NUMERIC(19, 4) NOT NULL CHECK (quantity >= 0),
    avg_cost      NUMERIC(19, 4) NOT NULL CHECK (avg_cost >= 0),
    version       BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT uq_position_portfolio_instrument UNIQUE (portfolio_id, instrument_id)
);

CREATE TABLE cash_balance (
    portfolio_id UUID PRIMARY KEY REFERENCES portfolio (id),
    amount       NUMERIC(19, 4) NOT NULL CHECK (amount >= 0),
    version      BIGINT         NOT NULL DEFAULT 0
);
