# Observability Guide

## Signals to monitor

Track request volume, error rate, and latency for the HTTP API. For asynchronous processing, monitor pending outbox count, oldest pending event age, publish failures, consumer lag, and event processing failures. For the domain, monitor donation and claim state transitions and expiry-job outcomes.

## Logs

Use structured logs with a request or correlation identifier so a request can be followed across application components. Include operation names and safe resource identifiers where appropriate. Never log bearer tokens, secrets, full payment credentials, or unnecessary personal information.

## Metrics and dashboards

Expose application metrics through the configured Prometheus endpoint and keep scrape configuration aligned with the deployed service name and port. Grafana panels should make API health and event-delivery health visible separately. Use rates for counters and include units in panel titles.

## Alert design

Alert on sustained symptoms rather than isolated transient errors. Useful conditions include elevated server-error rate, sustained latency regression, growing outbox backlog, stale oldest-event age, and persistent consumer lag. Include a runbook link and the first diagnostic step in each alert description.

## Operational review

After a deployment, confirm that metrics are arriving, dashboards show recent samples, and asynchronous processing is progressing. A healthy HTTP endpoint alone does not prove that event delivery is healthy.
