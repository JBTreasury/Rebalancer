# ADR-003: Block approval when compliance checks fail

- **Status:** Accepted
- **Date:** 2026-12-27

## Context

Every proposal is checked against two rules before approval: no more than 10% of a portfolio in one issuer, and no restricted tickers. A check can pass, fail, or not finish because of missing data, a bug or a timeout. We need to decide what happens in that third case.

## Decision

Fail closed. A proposal can be approved only when every active rule has a recorded pass.

- A failed rule, an error and a missing result all block approval.
- The server enforces this. Disabling the Approve button is only a convenience for the user.
- The response says which rule blocked approval, and whether it failed or could not be checked.
- There is no override in the first version.
- The 10% issuer limit has no exemptions. The gold and Treasury funds count toward it like any other holding.

## Alternatives considered

- **Fail open.** Trading continues during a fault, but unchecked trades can go out exactly when the system is unhealthy.
- **Warn and let the manager decide.** Flexible, but an override is only safe with user roles and an audit trail, which the first version does not have.

## Consequences

- A fault in compliance stops all approvals. A delayed trade is usually cheaper and easier to correct than a prohibited one.
- Blocking has its own cost: a portfolio stays off target while approval is unavailable.
- Each model must target less than 10% in the gold fund and in the Treasury fund, with some room for price moves. A model above the limit would produce proposals that can never be approved, so seed data needs a test for this.
- Tests must cover the error and missing-result cases as well as a plain failure.
- If compliance becomes a separate service, the same rule applies to timeouts and an open circuit breaker.

## Open question, to settle before PR 4

- **Are rules checked again at approval?** Prices can move after the proposal is made, so an earlier pass may be out of date.
