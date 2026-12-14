# Release Checklist

## Before merging

- [ ] Review the change against the API and product documentation.
- [ ] Run `./mvnw verify` with Docker available for Testcontainers.
- [ ] Check formatting, migration ordering, and backward compatibility.
- [ ] Confirm no credentials, tokens, or personal data entered the diff.
- [ ] Add or update tests for authorization, ownership, and lifecycle changes.
- [ ] Review OpenAPI output when endpoint contracts change.

## Deployment

- [ ] Confirm PostgreSQL backup and restore procedures are available.
- [ ] Apply Flyway migrations through the normal application startup path.
- [ ] Verify Keycloak issuer, realm roles, and client configuration.
- [ ] Verify Kafka connectivity and outbox publisher health.
- [ ] Keep optional AI intake disabled unless provider configuration and review ownership are ready.
- [ ] Check health and Prometheus endpoints after deployment.

## After deployment

- [ ] Exercise a read-only health check and a representative authenticated flow.
- [ ] Watch application errors, outbox backlog, consumer lag, and HTTP latency.
- [ ] Confirm Grafana dashboards receive fresh metrics.
- [ ] Record the deployed commit and any operational follow-up.
