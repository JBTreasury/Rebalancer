-- What each portfolio was worth at each tick, for the dashboard chart
CREATE TABLE portfolio_value (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    portfolio_id UUID           NOT NULL REFERENCES portfolio (id),
    market_day   INTEGER        NOT NULL,
    market_time  TEXT           NOT NULL,
    value        NUMERIC(19, 4) NOT NULL
);

CREATE INDEX ix_portfolio_value_recent ON portfolio_value (portfolio_id, id DESC);
