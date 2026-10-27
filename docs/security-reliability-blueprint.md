# Security and Reliability Blueprint

## Architecture

```text
Mobile apps
  -> WAF/API gateway -> stateless Spring Boot API
                         |-> PostgreSQL (tenant-scoped rows + RLS)
                         |-> Redis (cache/rate limits only)
                         |-> private object storage (media)
                         |-> broker/queues -> provider, AI, courier, billing workers
                         |-> metrics, traces, audit logs, alerts
External webhooks -> verified ingress -> durable inbox -> async processing
```

Keep the first release as a modular Spring Boot application: identity/tenants, catalog, conversations, orders, payments, fulfillment, reviews, billing, media, and integrations. Use ports/adapters around WhatsApp, Messenger, payment, courier, storage, queue, and AI providers so replacements remain possible.

## Reliability targets

| Capability | Initial target |
|---|---:|
| API availability | 99.9% monthly |
| Critical-write RPO | <= 5 minutes |
| Regional recovery RTO | <= 60 minutes |
| Normal API latency | p95 <= 500 ms; p99 <= 2 seconds |
| Webhook acceptance | p95 <= 2 seconds after durable inbox write |
| Message processing | 99% within 5 minutes |
| Image matching | 95% within 30 seconds, asynchronously |

Use an error budget. Do not promise 100% availability.

## Non-negotiable security controls

- Every tenant-owned table has `tenant_id`; enforce authorization in the service layer and PostgreSQL Row-Level Security.
- Derive tenant membership from the authenticated principal; never trust a client-supplied tenant ID.
- Separate platform and tenant administrators. Require MFA and step-up authentication for exports, billing, token rotation, and destructive actions.
- Store provider tokens only in a managed secret store or encrypted token vault. Never log tokens or raw authorization headers.
- Use short-lived access tokens, rotating refresh tokens, session revocation, device/session visibility, and admin MFA.
- Keep media private, scan uploads, enforce type/size limits, and issue short-lived signed URLs.
- Treat message content and images as untrusted data; isolate image workers and disable unnecessary network access.
- Keep payment card data out of scope with provider-hosted payment flows; store only references and verified statuses.

## Webhook, queue, and payment correctness

1. Verify provider signature and payload limits on a dedicated ingress endpoint.
2. Write provider, account, event ID, payload hash, tenant mapping, timestamp, and processing state to a durable inbox.
3. Return success after durable acceptance; process asynchronously.
4. Enforce uniqueness on `(provider, provider_account_id, event_id)`.
5. Make handlers idempotent and order-tolerant; retry transient failures with exponential backoff and jitter.
6. Route poison events to a dead-letter queue and expose replay tooling with authorization and audit logs.
7. Write domain state and an outbox event in one database transaction. Consumers use idempotency records.
8. Reconcile orders, payments, subscriptions, messages, and courier status against providers on a schedule.
9. Model order/payment states explicitly. Store money as integer minor units plus currency; never use floating point.

## Tenant isolation test matrix

For every endpoint, background job, export, search, cache key, queue message, media URL, and admin operation, verify that tenant A cannot read, mutate, infer, or delete tenant B data. Add negative tests for guessed IDs, bulk filters, stale sessions, retries, and provider events mapped to the wrong tenant.

## Resilience and recovery

- Run multiple application instances across failure zones with readiness checks and connection draining.
- Use PostgreSQL point-in-time recovery, replicas, encrypted backups, and a separately controlled backup credential.
- Enable object-storage versioning and deletion protection for critical media and audit data.
- Test representative restores monthly and full recovery quarterly; record measured RPO/RTO.
- Keep infrastructure as code and recovery runbooks outside the primary production account.
- Degrade safely: queue provider messages, allow manual image matching, show last-known courier status, and keep commerce usable when analytics is unavailable.
- Never silently lose data; use `pending`, `unknown`, or `needs_review` states.

## Observability and response

Track availability, latency, saturation, database health, queue age/depth, webhook acceptance/processing, provider errors, token expiry, media scanning, reconciliation mismatches, backup freshness, and per-tenant quotas. Redact message bodies, tokens, payment data, and unnecessary personal data.

SEV-1 includes suspected cross-tenant exposure, payment integrity issues, or broad outage. Assign an incident commander, preserve evidence, contain first, communicate on a fixed cadence, recover from a tested runbook, and complete a blameless review with owners and due dates.

## Secure delivery gates

- Protected branches, review, secret scanning, SAST, dependency/SCA, container/IaC scanning, and artifact provenance.
- Unit and integration tests for authorization, state machines, migrations, idempotency, retries, and money handling.
- Provider contract tests and compatibility checks before API-version changes.
- Load tests for API traffic, webhook bursts, queues, media, and noisy tenants.
- DAST and independent penetration testing before launch and after material changes.
- Feature flags and kill switches for provider sends, AI matching, risky migrations, and automation.

## Risk register

| ID | Risk | Priority | Required treatment |
|---|---|---|---|
| R-01 | Cross-tenant data access | Critical | RLS, deny-by-default authorization, negative isolation tests, external review |
| R-02 | Provider token compromise | Critical | Secret vault, least privilege, redaction, rotation drill within 30 minutes |
| R-03 | Duplicate/lost webhook effects | High | Durable inbox, uniqueness constraint, idempotent handlers, reconciliation |
| R-04 | Database or operator data loss | Critical | PITR, immutable backups, restore drills meeting RPO/RTO |
| R-05 | Provider outage | High | Queue buffering, circuit breakers, manual fallback, status visibility |
| R-06 | Payment/refund mismatch | Critical | Explicit state machine, signed callbacks, reconciliation, dual approval |
| R-07 | Malicious image/file | High | Scanning, sandboxed worker, strict limits, restricted network |
| R-08 | Noisy-neighbor outage | High | Quotas, fair queues, bulkheads, per-tenant metrics |
| R-09 | PII retention/log leakage | High | Data inventory, redaction tests, retention jobs, access review |
| R-10 | Provider/dependency breaking change | Medium | Adapter contracts, pinned versions, canaries, upgrade calendar |
| R-11 | Vendor or staff lock-in | High | Portable exports, IaC, documented runbooks, exit exercises |
| R-12 | Maintenance neglect | High | Funded patching, API reviews, capacity reserve, annual architecture review |

## Phased build plan

### Phase 0 — foundations

Threat model, tenant model, data inventory, repository standards, CI security checks, infrastructure as code, secrets, audit policy, SLOs, and recovery ownership.

### Phase 1 — secure commerce core

Identity, tenants, roles, catalog, media pipeline, orders, payment review, audit log, migrations, inbox/outbox, queues, and admin controls.

### Phase 2 — provider integrations

WhatsApp/Messenger adapters, verified webhooks, retries, dead-letter queues, reconciliation, token lifecycle, rate limits, and status UI.

### Phase 3 — AI, courier, reviews, subscriptions

Isolated image service, manual overrides, courier adapters, review abuse controls, subscription entitlements, billing reconciliation, and kill switches.

### Phase 4 — production hardening

Multi-zone deployment, recovery region, canaries, runbooks, on-call, status page, privacy workflows, cost controls, independent security test, and game day.

### Phase 5 — continuous operation

Monthly risk/access/backup review; quarterly disaster, provider, and dependency exercises; annual penetration and architecture reviews; planned migrations before support ends.

## Immediate checklist

- [ ] Define tenant, membership, provider-account, retention, and audit models.
- [ ] Add `tenant_id` and RLS to tenant-owned tables.
- [ ] Implement authentication, refresh-token rotation, admin MFA, revocation, and audit events.
- [ ] Implement inbox/outbox, idempotency, retries, DLQ, replay authorization, and reconciliation.
- [ ] Implement payment/order state machines and signed callback verification.
- [ ] Implement private media upload, scanning, limits, signed URLs, and lifecycle deletion.
- [ ] Add dashboards and alerts for SLOs, queues, provider health, backups, security, and financial reconciliation.
- [ ] Run restore, isolation, outage, token-rotation, and overload drills before production provider accounts.
