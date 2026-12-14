# Troubleshooting

## API does not start

Check environment configuration first, then confirm PostgreSQL, Kafka, and Keycloak are reachable. Inspect the first application startup exception rather than relying only on the final shutdown message.

## Requests return 401

Verify the bearer token is present, unexpired, issued by the configured Keycloak realm, and signed by the expected issuer. Confirm the resource-server issuer configuration matches the token issuer.

## Requests return 403

Check the realm role mapping and the endpoint's required role. For donor and recipient write operations, also verify that the identity claim matches the resource owner; a valid role does not grant access to another user's records.

## Donation cannot be claimed

The donation may no longer be available, may have expired, or may already have an active reservation. Read its current lifecycle state before retrying. A concurrent winner is expected to receive the reservation.

## Impact totals appear delayed

Inspect pending outbox rows, publisher logs, broker health, and consumer lag in that order. Delivery is asynchronous; do not manually increment impact totals.

## AI intake is unavailable

AI intake is optional and disabled unless explicitly configured. Verify the feature flag and provider settings. The core donation and matching flows should remain usable without an AI provider.
