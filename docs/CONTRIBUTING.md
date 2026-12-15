# Contributing to PlateRelay

## Before making a change

Read the product, API, security, and testing guides relevant to the area you are changing. Keep pull requests focused and explain the user-visible or operational reason for the change.

## Implementation expectations

- Keep controllers thin and place business rules in services.
- Preserve explicit donation and claim lifecycle transitions.
- Enforce role checks and resource ownership on every protected write path.
- Keep database changes migration-driven and compatible with existing data.
- Persist integration events transactionally through the outbox pattern.
- Keep AI-generated intake content untrusted and subject to donor review.

## Tests

Add focused tests for the changed behavior, including negative authorization and invalid-state cases where relevant. Use integration tests for persistence, transaction, and concurrency behavior. Run the Maven verification lifecycle before opening a pull request; Testcontainers checks require Docker.

## Pull request checklist

- [ ] Explain the problem and the chosen approach.
- [ ] Include tests for expected and rejected behavior.
- [ ] Update API or operational documentation when contracts or runbooks change.
- [ ] Review migrations and backward compatibility.
- [ ] Confirm secrets and personal data are not included in the diff.
- [ ] Record any follow-up work or known limitations.
