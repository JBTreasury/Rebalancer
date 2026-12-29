# ADR-006: Host the demo on Render, with Kafka on Aiven

- **Status:** Accepted
- **Date:** 2026-12-28

## Context

The demo must open from one link, at any time, without a wait. It needs a web app, Postgres, Kafka and a schema registry, for a small monthly cost, and one person looks after all of it.

## Decision

- **Render** runs the app from the `Dockerfile` and hosts Postgres. `render.yaml` describes both, so the setup is reviewed like code.
- **Aiven** runs Kafka and the schema registry on its free tier.
- Render deploys `main` only after CI passes.
- Secrets are environment variables, never files in the repo.

## Alternatives considered

- **AWS (ECS Fargate, RDS and MSK).** Closer to what a large company runs, but MSK and a load balancer cost far more each month than this demo needs, and there is much more to set up and secure.
- **Render's free plan.** It sleeps when unused, so the first visitor would wait, and the simulated market would stop.
- **Kafka in a container next to the app.** It does not fit in 512 MB, and its data would be lost at each deploy.

## Consequences

- The app must fit in 512 MB, so Java's heap is limited to 256 MB.
- The free Kafka plan allows five topics with two partitions each, which is exactly what the app uses. Retries therefore happen inside the consumers, not in extra topics.
- There is one instance, so rate limits and the simulated market can live in memory (ADR-004).
- A deploy pauses the market for about a minute. The clock, prices and portfolios continue from the database, but a recession in progress ends.

## Moving to AWS later

The app reads every address and secret from environment variables, so its code would not change.

| Now | On AWS |
| --- | --- |
| Render web service | ECS Fargate behind an Application Load Balancer |
| Render Postgres | RDS for PostgreSQL |
| Aiven Kafka and registry | MSK, with a schema registry that uses the same API |
| Render environment variables | Secrets Manager |
| `render.yaml` | Terraform or CDK |

Running more than one instance would first need the rate limits in a shared store, and the market simulator and scheduled jobs limited to one instance at a time.
