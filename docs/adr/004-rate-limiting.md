# ADR-004: Rate limits in the app, floods handled at the edge

- **Status:** Accepted
- **Date:** 2026-12-27

## Context

The demo is public and has no login, so anyone can send it requests. There are two different problems:

- **One client sending too much,** through a script, a retry loop or repeated clicking.
- **A network flood,** which can exhaust a small instance before application code runs.

## Decision

Handle each problem where it can be stopped.

- **In the app:** a per-IP rate limit. Requests over the limit get `429`. Repeated abuse blocks that IP for 15 minutes with `403` and opens a case in the review inbox, where it can be unblocked.
- **At the edge:** Render's built-in Cloudflare layer filters network-level floods. We do not build this ourselves.

Counters and blocks are kept in memory, so a flood does not become a flood of database writes.

The app runs behind a proxy, so the client IP comes from `X-Forwarded-For`. A client can send its own value in that header. The app must use only the entry added by the trusted proxy; the exact position will be confirmed on Render before launch.

The "click storm" demo simulates requests on the server from `203.0.113.0/24`, a range reserved for documentation. It sends no real flood to the host.

## Alternatives considered

- **App only.** Cannot stop traffic that overwhelms the instance first.
- **Edge only, with our own Cloudflare rules.** Stronger, but needs a custom domain and hides the behaviour we want to demonstrate and test.
- **Shared counters in Redis.** Needed with several instances. We run one.

## Consequences

- Limits and blocks reset when the app restarts, and would not be shared across instances.
- People behind one shared IP share one limit, so the limit must allow for normal use.
- An attacker with many IPs can stay under a per-IP limit.
- Rate limiting controls request volume. It does not recognise duplicate orders; ADR-005 does.
