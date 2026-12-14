# Payment Service Runbook

Owner: Payments Platform team. Escalation: #payments-oncall, then the Payments Engineering Manager.

## Service overview

The payment-service accepts payment instructions over REST (`POST /v1/payments`), validates them, reserves funds through the ledger-service and publishes a `PaymentInitiated` event to the Kafka topic `payments.initiated`. The payment-gateway-adapter consumes that topic and submits payments to the Faster Payments scheme.

Normal throughput is 120 requests per second at peak, with p99 latency under 400 ms.

## Alert: High 5xx error rate (> 2% for 5 minutes)

1. Check the Datadog dashboard "Payments - Golden Signals" to see whether errors are on one endpoint or all.
2. Check recent deployments with `kubectl rollout history deployment/payment-service -n payments`.
3. If errors started within 30 minutes of a deployment, roll back: `kubectl rollout undo deployment/payment-service -n payments`.
4. If the ledger-service is returning timeouts, the circuit breaker will open after 50% failures in a 20-request window. Payments are then rejected with HTTP 503 and code `LEDGER_UNAVAILABLE`. Escalate to the Ledger team.
5. Post an update in #incidents every 30 minutes until resolved.

## Alert: Database connection pool exhausted

Symptoms: errors containing `HikariPool-1 - Connection is not available, request timed out after 30000ms`.

1. Check for long-running queries in PostgreSQL: `SELECT pid, now() - query_start AS duration, query FROM pg_stat_activity WHERE state = 'active' ORDER BY duration DESC;`
2. The pool size is 20 per pod (`spring.datasource.hikari.maximum-pool-size`). Do not raise it above 30 without DBA approval, because the database allows 400 connections in total.
3. As a short-term fix, scale out: `kubectl scale deployment/payment-service --replicas=8 -n payments`.
4. Raise a problem ticket for the slow query.

## Duplicate payments

Every request must carry an `Idempotency-Key` header. Keys are stored for 24 hours. If customers report duplicate payments, search the logs for the payment reference and check whether two different idempotency keys were used. If so, the client app is at fault and the Mobile team must be informed.

## Recovery time objectives

- RTO: 30 minutes
- RPO: 0 (no payment may be lost; Kafka topics use `acks=all` and replication factor 3)
