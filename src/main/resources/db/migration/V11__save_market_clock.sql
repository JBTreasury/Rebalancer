-- Where the simulated clock stands, so a restart or deploy continues instead of going back to day 1
CREATE TABLE market_clock (
    id              INTEGER PRIMARY KEY CHECK (id = 1), -- only ever one row
    minutes_elapsed BIGINT NOT NULL CHECK (minutes_elapsed >= 0)
);

-- A database already in use continues from its last chart point. Each day has 390 minutes from 09:30.
INSERT INTO market_clock (id, minutes_elapsed)
SELECT 1, coalesce((SELECT (market_day - 1) * 390 + extract(epoch FROM market_time::time - TIME '09:30') / 60
                    FROM portfolio_value ORDER BY id DESC LIMIT 1), 0);
