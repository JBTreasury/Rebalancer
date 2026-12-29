CREATE TABLE orders (
    id              UUID PRIMARY KEY,
    -- Built from the proposal and ticker, so one proposal can never create the same order twice
    client_order_id TEXT           NOT NULL UNIQUE,
    portfolio_id    UUID           NOT NULL REFERENCES portfolio (id),
    instrument_id   UUID           NOT NULL REFERENCES instrument (id),
    ticker          TEXT           NOT NULL,
    side            TEXT           NOT NULL CHECK (side IN ('BUY', 'SELL')),
    quantity        NUMERIC(19, 4) NOT NULL CHECK (quantity > 0),
    filled_quantity NUMERIC(19, 4) NOT NULL DEFAULT 0 CHECK (filled_quantity >= 0),
    status          TEXT           NOT NULL CHECK (status IN ('NEW', 'PARTIALLY_FILLED', 'FILLED')),
    created_at      TIMESTAMPTZ    NOT NULL,
    version         BIGINT         NOT NULL DEFAULT 0
);

CREATE INDEX ix_orders_portfolio_status ON orders (portfolio_id, status);

-- One row per Idempotency-Key, with the response to repeat
CREATE TABLE idempotency_record (
    idempotency_key TEXT PRIMARY KEY,
    request_hash    TEXT        NOT NULL,
    response        TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
