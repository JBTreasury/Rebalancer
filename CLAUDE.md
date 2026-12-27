# Rebalancer: project rules

Portfolio rebalancing and order management demo. The full plan is in `docs/blueprint.md`, which is gitignored and exists only on Joe's machine. Never commit it. Its **3-week plan** section is the current scope; where other sections differ (separate services, OAuth2, Terraform, a second ADR list), the 3-week plan wins.

## Stack

- Java 25 and Spring Boot 4, as one modular monolith (ADR-001)
- Postgres with Flyway, Spring Data JPA and Hibernate
- Kafka with Avro and a Schema Registry
- React and TypeScript dashboard, served by the app
- JUnit and Testcontainers; GitHub Actions for CI

Many online examples target Spring Boot 3. Check the Spring Boot 4 docs before relying on an older API or dependency name.

## Test first

1. Write a failing test. Joe writes or approves every test before any code is written to pass it.
2. Run it, confirm it fails for the expected reason, and commit it alone as `test:`.
3. Write the least code that passes, run the tests, and commit as `feat:`.
4. Tidy up in a separate `refactor:` commit if needed.

Never put a new test and the code that makes it pass in the same commit. Never weaken or delete a test to get a green build.

## Joe hand-writes these

Do not write the first version of these, even when a task depends on one. Stop and say it is needed. Explaining concepts, answering questions and reviewing Joe's version are all welcome.

| Piece | PR |
| --- | --- |
| First Flyway migration | 2, `feature/drift` |
| Drift controller | 2, `feature/drift` |
| `OrderEvent.avsc`, the first Avro schema | 5, `feature/orders-idempotency` |
| Fill consumer: `exec_id` dedupe, retry, then DLT | 6, `feature/fills` |
| GraphQL schema file | 7, `feature/graphql` |

Claude may write the rest. Joe reads every line before it is merged, so keep changes small and explain anything non-obvious.

## Git

- One branch per PR, using the branch names and order in the PR plan below.
- [Conventional Commits](https://www.conventionalcommits.org/): `docs:`, `test:`, `feat:`, `refactor:`, `ci:`, `chore:`, with an optional scope such as `feat(kafka):`.
- Merge into `main` only when CI is green. A red build right after a `test:` commit is expected.
- Use a merge commit or rebase, never squash, so the test-first history survives.
- Each PR description covers what it does, how to test it, what Claude wrote and what Joe changed, and the related ADR.
- Each PR adds an entry to `docs/ai-usage.md`.

## PR plan

Each PR is one branch, with commits in this order.

1. `docs/design`
    - `docs: add README skeleton with pitch, diagram and run steps`
    - `docs: add ADR-001 to ADR-005`
    - `chore: scaffold Spring Boot app, Docker Compose and CI`
2. `feature/drift`
    - `test: add failing drift calculator and endpoint tests`
    - `feat(db): add Flyway schema, entities with @Version and seed data`
    - `feat: implement drift calculation and GET drift endpoint`
    - `test: add repository and optimistic-locking integration tests`
    - `refactor: add ProblemDetail error handler and tidy DTOs`
3. `feature/market-simulator`
    - `test: add failing simulator and market-event tests`
    - `feat: add seeded price simulator with market and sector factors`
    - `feat: add tech sell-off, recession and IPO events`
    - `feat(kafka): publish price ticks as Avro`
4. `feature/rebalance`
    - `test: add failing rebalancer and compliance tests`
    - `feat: implement rebalancer with tolerance bands, lot sizes and cash buffer`
    - `feat: add issuer-limit and restricted-list rules and the propose endpoint`
5. `feature/orders-idempotency`
    - `test: add failing idempotency tests for approval`
    - `feat: add approve endpoint with Idempotency-Key and stored responses`
    - `feat(kafka): add OrderEvent schema and transactional outbox`
6. `feature/fills`
    - `test: add failing fill consumer, replay and concurrency tests`
    - `feat: add broker simulator with partial fills and slippage`
    - `feat: add fill consumer with exec_id dedupe, retry and DLT`
    - `ci: add Avro schema compatibility check`
7. `feature/graphql`
    - `test: add failing GraphQL portfolio query tests`
    - `feat: add GraphQL schema and resolvers`
8. `feature/security-review`
    - `test: add failing rate-limit, block-list and review-inbox tests`
    - `feat: add per-IP rate limit and temporary block list`
    - `feat: add review inbox for duplicates, key reuse and blocked IPs`
9. `feature/dashboard`
    - `feat(ui): add dark-mode dashboard with value chart and holdings`
    - `feat(ui): add event, retry-storm and click-storm buttons and the inbox page`
    - `feat: add demo reset endpoint behind an admin key`
10. `release/render`
    - `chore: add Dockerfile, Render config and Aiven profile`
    - `docs: finish README with live link and demo GIF`

## Code conventions

- Money and quantities are `BigDecimal` in Java and `NUMERIC(19,4)` in Postgres. Never `double` or `float`.
- Use constructor injection with final fields, and records for DTOs.
- Positions, cash and orders use `@Version`.
- REST handles writes and GraphQL handles dashboard reads. The drift endpoint is the one planned REST read.
- REST errors are `ProblemDetail` responses.
- Modules do not read each other's tables (ADR-001).

## Data and secrets

Use synthetic data only, in the repo and in prompts. Never commit secrets.

## Design decisions

ADRs are in `docs/adr/`. Read the relevant one before changing behaviour it covers. If a change contradicts an ADR, raise it before writing code.
