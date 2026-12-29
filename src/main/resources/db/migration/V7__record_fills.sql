CREATE TABLE fill (
    -- Unique, so a fill that arrives twice is stored once
    exec_id     TEXT PRIMARY KEY,
    order_id    UUID           NOT NULL REFERENCES orders (id),
    quantity    NUMERIC(19, 4) NOT NULL CHECK (quantity > 0),
    price       NUMERIC(19, 4) NOT NULL CHECK (price > 0),
    occurred_at TIMESTAMPTZ    NOT NULL
);

CREATE INDEX ix_fill_order ON fill (order_id);

-- Fills the portfolio module has already applied. It keeps its own list because it reads the topic
-- separately from the orders module (ADR-001).
CREATE TABLE portfolio_processed_fill (
    exec_id      TEXT PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- A fill has already happened at the broker, so it must be recorded even if it overdraws the cash.
-- The rebalancer's cash buffer is what prevents overdrafts.
ALTER TABLE cash_balance DROP CONSTRAINT cash_balance_amount_check;
