# Operations Runbook

## Local startup

1. Copy the documented environment template and provide local-only credentials.
2. Start the dependencies with `docker compose up -d`.
3. Run the API with `./mvnw spring-boot:run` (or `mvn spring-boot:run` when Maven is installed).
4. Check `/actuator/health` before exercising authenticated endpoints.
5. Open the generated OpenAPI UI to inspect the active API contract.

Do not commit real API keys, database passwords, or identity-provider secrets.

## Health checks

- Use `/actuator/health` for application readiness.
- Use `/actuator/prometheus` to verify metrics scraping.
- Check the API container and PostgreSQL, Kafka, and Keycloak container health before debugging application behavior.
- For local observability, start the optional monitoring profile and inspect the provisioned Grafana dashboard.

## Incident triage

1. Record the failing endpoint, timestamp, request ID, and sanitized response.
2. Check application logs and dependency health.
3. For missing impact updates, inspect pending outbox rows before investigating the Kafka consumer.
4. For a reservation conflict, inspect the donation and claim lifecycle before retrying.
5. Preserve database state and relevant logs before restarting services.

## Recovery principles

Outbox delivery is retryable and the impact consumer deduplicates event IDs. Prefer allowing the publisher to retry over manually inserting events or editing ledger rows. Never manually mark a donation or claim complete to bypass its lifecycle.
