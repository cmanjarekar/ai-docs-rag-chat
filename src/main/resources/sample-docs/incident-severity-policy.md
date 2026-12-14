# Incident Severity Policy

## Severity levels

| Severity | Definition | Response | Updates |
|---|---|---|---|
| SEV1 | Customer-facing outage, payments failing, or data breach | Incident commander paged within 5 minutes, bridge call opened | Every 30 minutes to stakeholders |
| SEV2 | Major feature degraded for many customers, workaround exists | On-call engineer responds within 15 minutes | Every hour |
| SEV3 | Minor issue, few customers affected | Next business day | Daily |
| SEV4 | Cosmetic or internal-only issue | Backlog | None |

## Roles

- **Incident Commander (IC):** coordinates the response and makes decisions. Does not debug.
- **Communications lead:** posts stakeholder updates in #incidents and on the status page.
- **Subject-matter experts:** investigate and fix.

## Regulatory reporting

Any SEV1 affecting payments must be reported to the Head of Operational Resilience within 1 hour, because major operational incidents may need to be reported to the FCA and PRA.

## After the incident

A blameless post-incident review is required for every SEV1 and SEV2 within 5 working days. It must include: timeline, root cause, customer impact, what went well, and actions with owners and due dates.
