# API Conventions

## Resource design

Use resource-oriented paths and keep endpoint responsibilities narrow. Collection endpoints should support predictable pagination, while detail endpoints should identify one resource. Avoid exposing persistence entity shapes directly; use request and response DTOs.

## Validation and errors

Validate required fields, ranges, and cross-field constraints at the API boundary. Return consistent client errors for invalid input and state conflicts. Do not expose stack traces, SQL details, token contents, or internal class names in responses.

## Authorization

Authentication establishes the caller identity; authorization decides whether that caller may perform the operation. Enforce both the required role and ownership of the target donor or recipient resource. Never trust an owner identifier supplied only in the request body when a verified identity claim is available.

## Idempotency and concurrency

For operations that may be retried by clients, define an idempotency strategy and persist enough information to recognize a repeated request. Treat concurrent claim attempts as a normal domain conflict: the system must not reserve the same donation for two recipients.

## Contract maintenance

Update the API reference and OpenAPI description when request, response, status, or authentication behavior changes. Add tests for success, validation failure, authorization failure, and lifecycle conflict cases.
