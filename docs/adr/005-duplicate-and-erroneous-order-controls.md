# ADR-005: Duplicate and erroneous order controls

- **Status:** Accepted
- **Date:** 2026-12-27

## Context

Duplicates are normal in this system. Users double-click, clients retry after timeouts, and Kafka can deliver a message more than once. Without controls, each of these could trade twice or count a fill twice.

Regulators treat this as a real risk:

- **[SEC Rule 15c3-5](https://www.ecfr.gov/current/title-17/chapter-II/part-240/subject-group-ECFRc8401dcba174f73/section-240.15c3-5), paragraph (c)(1)(ii),** requires broker-dealers with market access to have controls reasonably designed to prevent erroneous orders. That means rejecting orders that exceed appropriate price or size parameters, or "that indicate duplicative orders."
- **[FINRA's 2017 exam findings](https://finra.org/industry/2017-report-exam-findings/market-access-controls)** say that balancing prevention of erroneous or duplicative orders "while not unduly inhibiting trading can be challenging."

In our terms, a control that is too strict stops legitimate trades, and one that is too loose lets duplicates through.

**Scope:** the rule applies to broker-dealers, not directly to asset managers. Rebalancer models internal controls that an asset manager's order system might run before orders reach a broker. It does not claim compliance with the rule.

## Decision

Reject certain duplicates automatically, and send patterns that need judgement to a person.

| Layer | Control | Result |
| --- | --- | --- |
| Commands | `Idempotency-Key` on approval, stored with a request hash and the response under a unique constraint | Same key and body: the stored response is returned. Same key, different body: `422` |
| Proposal | A proposal can be approved only once | A second approval under a new key cannot create more orders |
| Fills | Unique `exec_id`, saved in the same transaction as the position and cash update | A replayed fill changes nothing |
| Erroneous orders | Compliance rules before approval (ADR-003) | A trade that breaks a rule is blocked |
| People | Review inbox | Repeats are grouped into one case with a count. Key reuse with a different body opens a high-severity case |

The database constraints make the guarantee. An application check alone could let two simultaneous requests through.

## Alternatives considered

- **Reject orders that look alike within a time window.** Catches duplicates sent under different keys, but also blocks legitimate repeat trades. This is the tuning problem FINRA describes.
- **Rely on Kafka's exactly-once features.** They do not cover HTTP retries, or a broker sending the same execution twice.
- **Log duplicates without a review inbox.** Simpler, but nobody sees the pattern.

## Consequences

- Retrying is safe for clients and for Kafka consumers.
- Exact matching avoids false positives, but relies on correct identifiers. A broker that resends one execution under a new `exec_id` would be counted twice.
- Stored keys and responses need a retention period, which is not yet chosen.
- The first version has no price or order-size limit and no order-flow limit. A circuit breaker for the latter is listed in the README as designed, not yet built.
- Review cases provide evidence for tuning any future look-alike control.
