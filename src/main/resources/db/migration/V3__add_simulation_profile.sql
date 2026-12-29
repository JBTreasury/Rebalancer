-- How each instrument behaves in the simulated market. Both are yearly fractions: 0.40 is 40%.
ALTER TABLE instrument
    ADD COLUMN volatility      NUMERIC(6, 4) NOT NULL DEFAULT 0.2 CHECK (volatility >= 0),
    ADD COLUMN expected_growth NUMERIC(6, 4) NOT NULL DEFAULT 0;

UPDATE instrument
SET volatility      = CASE sector
                          WHEN 'Technology' THEN 0.36
                          WHEN 'Energy' THEN 0.32
                          WHEN 'Consumer' THEN 0.27
                          WHEN 'Materials' THEN 0.26
                          WHEN 'Communications' THEN 0.25
                          WHEN 'Financials' THEN 0.24
                          WHEN 'Industrials' THEN 0.21
                          WHEN 'Health Care' THEN 0.18
                          WHEN 'Staples' THEN 0.12
                          WHEN 'Utilities' THEN 0.11
                          WHEN 'Gold' THEN 0.15
                          WHEN 'Treasuries' THEN 0.06
    END
    -- Stocks A to J in a sector get steadily jumpier
    + CASE WHEN sector IN ('Gold', 'Treasuries') THEN 0 ELSE (ascii(right(ticker, 1)) - ascii('A')) * 0.01 END,
    expected_growth = CASE sector WHEN 'Gold' THEN 0.03 WHEN 'Treasuries' THEN 0.04 ELSE 0.07 END;
