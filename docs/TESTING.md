# Testing Strategy

## Test layers

- Unit tests cover matching rules, role mapping, and domain behavior with focused fixtures.
- Spring integration tests exercise HTTP, persistence, and transaction boundaries.
- PostgreSQL Testcontainers validate migrations, locking, and repository behavior against a real database engine.
- Load smoke tests exercise authenticated browse, publish, and match flows with k6.

## High-value scenarios

- Two recipients attempt to claim the same donation concurrently; only one reservation succeeds.
- Repeating a request with the same idempotency key does not create a second claim.
- Releasing a claim restores availability only while the donation remains valid.
- A claim held past donation expiry transitions to the expired outcome.
- A committed business change has its corresponding outbox event.
- Redelivering an event does not duplicate impact-ledger totals.
- Donors and recipients cannot mutate another identity's resources.
- AI suggestions remain drafts until the owning donor approves them.

## Running checks

Run the Maven verification lifecycle with `./mvnw verify` (or `mvn verify`). Testcontainers requires a working Docker environment. Run the k6 script separately against a configured local or test deployment; do not point smoke tests at production without explicit approval.

## Test quality

Prefer assertions on observable state transitions and persisted records over implementation details. Keep concurrency tests deterministic with bounded waits and explicit outcome assertions.
