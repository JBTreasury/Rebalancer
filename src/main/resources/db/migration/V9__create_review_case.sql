CREATE TABLE review_case (
    id         UUID PRIMARY KEY,
    type       TEXT        NOT NULL,
    subject    TEXT        NOT NULL,
    detail     TEXT        NOT NULL,
    status     TEXT        NOT NULL CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'RESOLVED')),
    -- How many times it happened
    signals    INTEGER     NOT NULL CHECK (signals > 0),
    first_seen TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_seen  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Repeats join the unresolved case. After it is resolved, the next one opens a new case.
CREATE UNIQUE INDEX ux_review_case_unresolved ON review_case (type, subject) WHERE status <> 'RESOLVED';
CREATE INDEX ix_review_case_last_seen ON review_case (last_seen DESC);
