# Architecture Overview

## Runtime components

PlateRelay is organized around the donation and claim lifecycle, with supporting modules for recipient discovery, intake, matching, platform configuration, and domain events. Keep business rules in the domain services rather than controllers so HTTP concerns remain separate from state transitions.

## Main request path

1. A client authenticates through the configured identity provider and sends an access token.
2. The API validates the token and applies role and resource-ownership checks.
3. A controller validates the request shape and delegates to the relevant service.
4. The service applies lifecycle rules and persists the state change through the repository layer.
5. Where a state change emits an integration event, persist the outbox record in the same database transaction.
6. Background delivery publishes committed outbox events to Kafka; consumers update downstream projections such as impact totals.

## Infrastructure boundaries

- PostgreSQL is the source of truth for donation, claim, and transactional outbox state.
- Kafka carries asynchronous domain events; it is not the authority for the current donation lifecycle.
- Keycloak provides identity tokens; the API remains responsible for authorization and ownership enforcement.
- Prometheus and Grafana support operational visibility without becoming part of the request path.

## Design constraints

Prefer explicit lifecycle transitions, transactional writes, idempotent event consumption, and bounded retries. Keep optional AI-assisted intake isolated from the core donation and matching flows. Generated suggestions must remain reviewable drafts until an authorized donor approves them.
