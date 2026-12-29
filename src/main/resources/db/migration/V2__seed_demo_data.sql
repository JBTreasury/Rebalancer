-- Demo data: 100 made-up stocks, two funds, and three $10 million portfolios.
-- Ids come from md5 of a name, so every database gets the same ones.

INSERT INTO instrument (id, ticker, name, issuer_id, sector, lot_size)
SELECT md5('instrument:' || s.code || l.letter)::uuid,
       s.code || l.letter,
       s.sector || ' Company ' || l.letter,
       md5('issuer:' || s.code || l.letter)::uuid,
       s.sector,
       10
FROM (VALUES ('TEC', 'Technology'), ('HLT', 'Health Care'), ('FIN', 'Financials'), ('CON', 'Consumer'),
             ('STA', 'Staples'), ('ENE', 'Energy'), ('IND', 'Industrials'), ('MAT', 'Materials'),
             ('UTI', 'Utilities'), ('COM', 'Communications')) AS s (code, sector)
CROSS JOIN unnest(string_to_array('A,B,C,D,E,F,G,H,I,J', ',')) AS l (letter);

INSERT INTO instrument (id, ticker, name, issuer_id, sector, lot_size, issuer_limit_exempt)
VALUES (md5('instrument:GLDF')::uuid, 'GLDF', 'Gold Fund', md5('issuer:GLDF')::uuid, 'Gold', 10, FALSE),
       (md5('instrument:TSYF')::uuid, 'TSYF', 'Treasury Bond Fund', md5('issuer:TSYF')::uuid, 'Treasuries', 10, TRUE);

-- Starting prices spread between $20 and $250
INSERT INTO instrument_price (instrument_id, price, updated_at)
SELECT id,
       CASE ticker
           WHEN 'GLDF' THEN 190
           WHEN 'TSYF' THEN 100
           ELSE 20 + (row_number() OVER (ORDER BY ticker) * 37) % 231
       END,
       now()
FROM instrument;

INSERT INTO model (id, name)
SELECT md5('model:' || name)::uuid, name
FROM unnest(ARRAY ['Growth', 'Balanced', 'Defensive']) AS name;

-- Each model adds up to 98%, leaving a 2% cash target
INSERT INTO model_weight (model_id, instrument_id, target_weight)
SELECT md5('model:' || w.model)::uuid, i.id, w.weight
FROM (VALUES
          ('Growth', '^TEC[A-E]$', 0.08),
          ('Growth', '^(HLT|CON)[A-C]$', 0.05),
          ('Growth', '^COM[A-B]$', 0.05),
          ('Growth', '^ENEA$', 0.04),
          ('Growth', '^GLDF$', 0.05),
          ('Growth', '^TSYF$', 0.09),
          ('Balanced', '^(TEC|HLT|FIN|CON|STA|ENE|IND|MAT|UTI|COM)[A-B]$', 0.027),
          ('Balanced', '^GLDF$', 0.08),
          ('Balanced', '^TSYF$', 0.36),
          ('Defensive', '^(STA|UTI|HLT)[A-C]$', 0.03),
          ('Defensive', '^GLDF$', 0.09),
          ('Defensive', '^TSYF$', 0.62)) AS w (model, pattern, weight)
JOIN instrument i ON i.ticker ~ w.pattern;

INSERT INTO portfolio (id, name, model_id)
SELECT md5('portfolio:' || name)::uuid, name, id
FROM model;

-- Buy each target weight, rounded down to whole lots
INSERT INTO position (id, portfolio_id, instrument_id, quantity, avg_cost)
SELECT md5('position:' || p.name || i.ticker)::uuid,
       p.id,
       i.id,
       floor(10000000 * w.target_weight / ip.price / i.lot_size) * i.lot_size,
       ip.price
FROM portfolio p
JOIN model_weight w ON w.model_id = p.model_id
JOIN instrument i ON i.id = w.instrument_id
JOIN instrument_price ip ON ip.instrument_id = i.id;

-- Whatever was not spent stays as cash
INSERT INTO cash_balance (portfolio_id, amount)
SELECT portfolio_id, 10000000 - sum(quantity * avg_cost)
FROM position
GROUP BY portfolio_id;
