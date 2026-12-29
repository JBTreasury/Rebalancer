# Rebalancer

Rebalancer spots when a portfolio has drifted from its target mix, proposes the trades to fix it, checks them against compliance rules, and applies the fills exactly once.

> All data is simulated, and nothing here is investment advice.

## How it works

1. A market simulator publishes prices for about 100 made-up tickers, a gold fund and a Treasury bond fund.
2. The portfolio module values three model portfolios (Growth, Balanced, Defensive) and measures drift from their target weights.
3. When drift passes a tolerance band, the rebalancer proposes trades that respect lot sizes and a cash buffer.
4. Compliance rules check every proposed trade. A failed check blocks approval.
5. The portfolio manager approves, and the trades become orders.
6. A simulated broker returns fills, some of them partial. Each fill updates positions and cash once, even if it is delivered twice.

## Architecture

One Spring Boot application with separate modules ([ADR-001](docs/adr/001-modular-monolith.md)).

```mermaid
flowchart TB
    UI[React dashboard]
    subgraph app[Spring Boot application]
        API[REST writes, GraphQL reads]
        SIM[Market simulator]
        PF[Portfolio: positions and drift]
        RB[Rebalancer: trade proposals]
        CO[Compliance rules]
        OMS[Orders and outbox]
        BR[Broker simulator]
        RI[Review inbox]
    end
    DB[(Postgres)]
    K[[Kafka, Avro and Schema Registry]]

    UI --> API
    API --> PF & RB & OMS & RI
    RB --> CO
    RB -->|approved trades| OMS
    SIM -->|price-ticks| K
    K -->|price-ticks| PF
    OMS -->|orders| K
    K -->|orders| BR
    BR -->|fills| K
    K -->|fills| OMS & PF
    app --> DB
```

**Stack:** Java 25, Spring Boot 4, Postgres, Flyway, Kafka, Avro, GraphQL, React, TypeScript, Testcontainers, GitHub Actions.

## Run it locally

You will need Docker and JDK 25.

```bash
git clone https://github.com/JBTreasury/Rebalancer.git
cd Rebalancer
docker compose up -d --wait   # Postgres, Kafka and Schema Registry
./mvnw package -DskipTests    # on Windows: .\mvnw.cmd package -DskipTests
java -jar target/rebalancer-0.0.1-SNAPSHOT.jar
```

Open http://localhost:8080. Click **Recession**, wait two minutes, then rebalance a portfolio. **Retry storm** and **Click storm** show the duplicate and flood controls at work.

Run all tests with `./mvnw verify`. Docker must be running, because the integration tests start their own Postgres and Kafka.

## What it proves

Each claim has a test.

| Claim | Test |
| --- | --- |
| Approving twice with the same key creates one set of orders | [`ApproveProposalIdempotencyIT`](src/test/java/com/rebalancer/rebalance/ApproveProposalIdempotencyIT.java) |
| A replayed fill changes nothing, and a bad message goes to a dead-letter topic | [`FillConsumerIT`](src/test/java/com/rebalancer/messaging/FillConsumerIT.java) |
| Two simultaneous fills leave the right final quantity | [`ConcurrentFillsIT`](src/test/java/com/rebalancer/portfolio/ConcurrentFillsIT.java) |
| Rebalancing ends within tolerance and keeps the cash buffer | [`RebalancerTest`](src/test/java/com/rebalancer/rebalance/RebalancerTest.java) |
| Trades that break a compliance rule are blocked | [`ComplianceRulesTest`](src/test/java/com/rebalancer/compliance/ComplianceRulesTest.java) |
| Event schemas stay backward compatible | [`OrderEventSchemaTest`](src/test/java/com/rebalancer/orders/OrderEventSchemaTest.java) |
| One abusive IP is limited without affecting others | [`IpRateLimitFilterTest`](src/test/java/com/rebalancer/ratelimit/IpRateLimitFilterTest.java) |
| The whole flow, from proposal to fills, ends on target | [`RebalanceFlowIT`](src/test/java/com/rebalancer/RebalanceFlowIT.java) |

## Why this matters

US broker-dealers with market access must have controls that reject erroneous orders, including ones that look like duplicates ([SEC Rule 15c3-5](https://www.ecfr.gov/current/title-17/chapter-II/part-240/subject-group-ECFRc8401dcba174f73/section-240.15c3-5)). FINRA notes that balancing those controls against unduly inhibiting trading "can be challenging" ([2017 exam findings](https://finra.org/industry/2017-report-exam-findings/market-access-controls)). The rule does not apply directly to asset managers. Rebalancer models the internal controls an asset manager might run before an order reaches a broker: see [ADR-005](docs/adr/005-duplicate-and-erroneous-order-controls.md) and the review inbox.

## Design decisions

| ADR | Decision |
| --- | --- |
| [001](docs/adr/001-modular-monolith.md) | One modular app now, services later |
| [002](docs/adr/002-partition-by-portfolio-id.md) | Partition order and fill topics by `portfolio_id` |
| [003](docs/adr/003-compliance-fails-closed.md) | Block approval when compliance checks fail |
| [004](docs/adr/004-rate-limiting.md) | Rate limits in the app, floods handled at the edge |
| [005](docs/adr/005-duplicate-and-erroneous-order-controls.md) | Duplicate and erroneous order controls |
| [006](docs/adr/006-hosting.md) | Host the demo on Render, with Kafka on Aiven |

## Designed, not yet built

These come after the first version:

- **Order-flow circuit breaker:** halts a portfolio when its order count or value per minute is abnormal. A person must resume it.
- **AI threshold-tuning assistant:** suggests control thresholds based on resolved review cases. A person approves every change.
- **Edge-level blocking:** drops abusive IPs before they reach the host.
- **AI explain button:** describes a proposal in plain English and cannot act on it.

**Out of scope:** real broker connections, FIX, derivatives, multi-currency, and user login and roles.

## How AI is used

Claude writes the code and tests, working from my plan and design decisions. I review each pull request and decide what is merged. The working rules are in [CLAUDE.md](CLAUDE.md).
