# Domain Event Delivery

## Transaction boundary

Business state and its outbox event are written in the same PostgreSQL transaction. This avoids the dual-write failure where a database update commits but publishing directly to Kafka fails.

## Publisher lifecycle

1. The application records a domain event with the business change.
2. The outbox publisher leases eligible pending rows.
3. It publishes the event to Kafka.
4. Successful delivery is recorded; transient failures remain eligible for retry.
5. Expired leases can be reclaimed after a worker interruption.

## Consumer idempotency

The impact consumer uses the event identifier as its deduplication key. Kafka may redeliver a message; processing the same event again must not increment impact totals twice.

## Troubleshooting

- Growing pending outbox count: inspect publisher logs, broker availability, and retry state.
- Repeated lease recovery: look for worker restarts or publish timeouts.
- Consumer lag: inspect Kafka health and consumer logs.
- Duplicate delivery: verify the event ID and ledger uniqueness constraint before changing data.

Do not delete pending outbox rows to clear a backlog. Fix the delivery failure and let the retry path recover.
