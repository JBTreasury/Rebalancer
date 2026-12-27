# ADR-001: One modular app now, services later

- **Status:** Accepted
- **Date:** 2026-12-27

## Context

Rebalancer has clear business areas: portfolio, rebalancing, compliance, orders and review. They could be separate services. But one person is building the first version in three weeks, and it will be hosted on one small instance. Separate services would add deployments, network failures and cross-service debugging before there is any load or team structure to justify them.

## Decision

Build one Spring Boot application with one module per business area.

- Each module owns its tables. Other modules do not query them.
- Modules call each other through small public interfaces.
- Orders and fills travel through Kafka even though the producer and consumer share a process. That is the boundary most likely to be split later.
- Order events are written through a transactional outbox, so a database commit and its event cannot disagree.

## Alternatives considered

- **Five services from the start.** Shows distributed deployment, but spends most of the time budget on infrastructure.
- **One app with no module rules.** Fastest at first, but hard to split later.

## Consequences

- There is one build, one deployment and one database to run.
- Approval can create orders in a single local transaction. Splitting the modules later would require a saga or an event-driven step there.
- The whole app scales and fails as a unit: a memory leak in the simulator can take down ordering.
- The compiler does not enforce module boundaries by default. They depend on review unless we add an automated check.

## When to split

Split out order management first, then portfolio, if one of these becomes true:

- one module needs to scale or deploy on a different schedule
- separate teams own the modules
- a fault in a non-critical module keeps affecting orders
