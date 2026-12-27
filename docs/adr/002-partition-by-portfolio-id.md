# ADR-002: Partition order and fill topics by portfolio_id

- **Status:** Accepted
- **Date:** 2026-12-27

## Context

Kafka guarantees order only within a partition, and the message key determines the partition. A fill changes both a position and the portfolio's cash balance. If two fills for one portfolio sit in different partitions, two consumers can process them at once and compete for the same cash row.

## Decision

| Topic | Key | Reason |
| --- | --- | --- |
| `orders`, `fills` | `portfolio_id` | One portfolio's events are handled in order, by one consumer at a time within a group |
| `orders-dlt`, `fills-dlt` | Same as the source | Failed messages can be traced and replayed by portfolio |
| `price-ticks` | `ticker` | Prices do not belong to a portfolio; only order within a ticker matters |

Each topic has 2 partitions, the limit on the Aiven free tier. Local development uses the same number.

Failed messages are retried inside the consumer. This holds up the partition briefly but preserves order, which separate retry topics would not.

## Alternatives considered

- **Key by ticker.** Fills for one portfolio could race on its cash balance.
- **Key by order_id.** Spreads load well, but has the same cash race.
- **No key.** Spreads load best, but gives no useful ordering.

## Consequences

- Contention on position and cash rows is rare. `@Version` stays as a backstop, because partitioning does not protect against other writers or a consumer group rebalance.
- A very large portfolio can create a hot partition.
- With 2 partitions, at most 2 consumers per group can work in parallel.
- Adding partitions later changes which partition a key maps to. Drain the topic first, or ordering can break during the change.
- Ordering does not prevent duplicates. ADR-005 covers those.
- A message sent to a DLT is applied out of order if it is replayed later. The fill logic must give the right final quantity anyway.
