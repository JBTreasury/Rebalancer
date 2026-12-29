-- Events waiting to be sent to Kafka. Written in the same transaction as the change they describe.
CREATE TABLE outbox_event (
    -- Counts up, so events are sent in the order they were written
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    topic        TEXT        NOT NULL,
    message_key  TEXT        NOT NULL,
    payload      BYTEA       NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at TIMESTAMPTZ
);

-- Small index, because only the few unsent rows are in it
CREATE INDEX ix_outbox_unpublished ON outbox_event (id) WHERE published_at IS NULL;
