-- Copies of the starting data, for the demo reset. Migrations run before the market opens, so in a new
-- database nothing has changed yet. A database that was already in use keeps its current values instead.
CREATE TABLE demo_start_price AS SELECT instrument_id, price FROM instrument_price;
CREATE TABLE demo_start_model_weight AS SELECT * FROM model_weight;
CREATE TABLE demo_start_position AS SELECT * FROM position;
CREATE TABLE demo_start_cash AS SELECT * FROM cash_balance;
