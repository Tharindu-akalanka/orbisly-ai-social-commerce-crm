# Orbisly AI Social Commerce CRM

Orbisly is a security-first, reliability-first, multi-tenant SaaS CRM for businesses selling through social conversations. It is designed for Android, iOS, and a responsive web dashboard, with a Java Spring Boot API, PostgreSQL, private product media, configurable catalogs, orders, payment review, multilingual AI assistance, and future official WhatsApp Business Platform and Facebook Messenger integrations.

## GitHub repository metadata

Recommended repository details:

- Repository name: `orbisly-ai-social-commerce-crm`
- Description: `Security-first, multi-tenant AI social commerce CRM for catalog, conversations, orders, payments, and multilingual customer support.`
- Visibility: Private during development; review security, licensing, and production readiness before making it public.
- Default branch: `main`
- Topics: `orbisly`, `social-commerce`, `crm`, `spring-boot`, `postgresql`, `multitenant`, `whatsapp-business`, `facebook-messenger`, `ai-assistant`, `sinhala`, `tamil`, `mobile-crm`

Never commit credentials, raw payment data, provider tokens, production database dumps, customer data, or local media files.

## Non-negotiable rules

1. This is a generic configurable platform. Never hard-code a denim, retail, delivery, or other industry workflow. Denim is only an example tenant configuration.
2. Every tenant-owned read, write, search, file path, queue event, AI request, and webhook event must be tenant-scoped.
3. Never store raw card numbers, CVV, track data, provider access tokens, or AI provider keys in the database, logs, queues, media storage, browser, or mobile app.
4. Real OnePay or any payment gateway is disabled until explicit product-owner approval. Keep `crm.payment.mode=mock` and `crm.payment.live-enabled=false`.
5. The product owner authorized backend-only Gemini integration for business learning and customer reply generation on 2026-11-04. Keep its key server-side. The default is guided/mock mode; live customer message delivery is still pending. AI never approves payments or refunds.
6. Zero downtime for 30 years cannot be guaranteed. Design for measurable SLOs, graceful degradation, tested recovery, provider replacement, and continuous maintenance.
7. Supplied visual references are inspiration only. Do not copy their brand, text, data, labels, icons, charts, or layout.

## Current status

This is an actively built backend foundation, not a finished production product.

The mobile-first Expo app and web client now include English/Sinhala language selection, owner business setup with a persistent learning chat and approved memories/reply style, configurable Gemini reply generation, and order fulfillment sections with tracking and event-date filters. The mobile app also supports product editing and base-stock adjustments. See [implementation details and remaining scope](docs/business-setup-implementation.md); live Meta onboarding and automatic message delivery remain pending.

## Product and billing model

- Target users: small and growing businesses managing social-commerce conversations, catalogs, customers, orders, and support.
- Channels: official WhatsApp Business Platform and Facebook Messenger in a later provider-enabled release.
- Languages: tenant-configured Sinhala, Tamil, English, and other supported languages; language behavior must not be hard-coded to one business.
- Orbisly Starter commercial model: one-time registration fee `LKR 2,500`, mandatory monthly base fee `LKR 2,000`, and AI usage billed from measured usage in a later billing cycle.
- Current development model: deterministic fake payment/invoice states only. The product owner must explicitly approve provider onboarding, hosted card setup, tokenized payment references, recurring/variable charges, and live notifications before any live implementation.
- Raw card data never enters Orbisly. Future production payment flow must use provider-hosted/tokenized collection and store only provider references and verified statuses.

## Reliability targets

Initial targets from the PRD:

- Monthly API availability: `99.9%`.
- Critical-write recovery point objective: `RPO <= 5 minutes`.
- Regional recovery time objective: `RTO <= 60 minutes`.
- Durable webhook acceptance: `p95 <= 2 seconds` after inbox storage.
- Required behavior during dependency outage: preserve data, retry safely, dead-letter poison events, and keep manual CRM/order review usable where possible.

These are targets to verify with monitoring, load tests, backup restoration, failover exercises, and incident runbooks; they are not claims that the current local build meets production SLOs.

Implemented:

- Java 17 Spring Boot API with PostgreSQL, Flyway, validation, Spring Security, and Actuator health checks.
- Tenant registration with mock `LKR 2,500` registration invoice and configured `LKR 2,000` monthly base price.
- BCrypt passwords, bearer sessions, persisted roles, logout, revocation, and token rotation.
- Owner/admin team-member provisioning with allow-listed roles, same-tenant role updates, and session-revoking suspension/deactivation.
- Tenant-scoped customers, channel identities, customer notes, tags, assignment, communication preferences, conversations, labels, audited internal notes, message delivery states, search, pagination, and retry idempotency.
- Generic products, SKU, price, currency, availability, custom attributes, variants, and private media metadata.
- Private local media storage with MIME/size limits, SHA-256, quarantine-first scan status, and download blocking until `CLEAN`.
- Draft orders with server totals, product/SKU snapshots, payment-review state machine, audit events, and transactional outbox events with claim/retry/dead-letter lifecycle.
- Mock invoice listing and deterministic simulated paid/failed/refunded states with idempotent callback inbox; no live payment calls.
- Tenant-scoped privacy data-rights request tracking with idempotency, legal-hold blocking, status lifecycle, and audit evidence; destructive deletion executor remains disabled.
- Versioned generic business profile, rollback, structured facts, persistent business-learning chat, owner-approved reply-style memories, optional Gemini generation, usage records, and tenant-level AI limit/kill-switch controls.
- Provider-neutral channel connection records and secret-manager references; no live WhatsApp/Messenger connection.
- Authenticated test webhook inbox, duplicate-event protection, and HMAC-SHA256 verifier for future provider ingress.
- Request correlation IDs (`X-Request-Id`), restrictive security headers, and immutable audit records for key mutations.
- Consistent JSON API error responses with validation field details, safe request IDs, and no unexpected internal error disclosure.
- Same-origin web registration/sign-in, tenant-scoped overview and list views, test-mode billing notice, and in-memory-only browser bearer-token handling.

Still incomplete:

- Official WhatsApp/Messenger OAuth, provider adapters, live webhooks, outbound workers, delivery reconciliation, and outage tests.
- PostgreSQL RLS, full negative cross-tenant integration tests, MFA, password reset, invitation/revocation lifecycle, and support-access controls.
- External malware scanning, thumbnails, cloud object storage, signed URLs, lifecycle cleanup, and restore testing.
- Courier adapters, reviews, notifications, reporting, and full inventory reconciliation/stock-adjustment workflows.
- Advanced AI product retrieval, stronger prompt-injection defenses, automatic-send approval policy, spend alerts, and Gemini provider-cost reconciliation; the Gemini adapter and tenant unit-limit/kill-switch checks are implemented.
- Subscription ledger, AI usage finalization, dunning, refunds/reconciliation, and complete mock billing callbacks.
- Python image-matching service, Android/iOS device/release verification, and remaining mobile/web detail/action workflows.
- First successful remote CI run, cloud-specific infrastructure as code, production deployment, backups/PITR, disaster recovery, load tests, and independent security review.

GitHub Actions CI is defined under `.github/workflows/`. It checks formatting on files changed from the PR/push base, runs PostgreSQL-backed Maven verification and builds the JAR, verifies live payment remains disabled, runs CodeQL and full-history Gitleaks scans, reviews dependency changes, and uses Dependabot for Maven and Actions updates. The provider-neutral API container baseline is in `Dockerfile`; cloud infrastructure and the first successful remote workflow run are still pending.

## Architecture

```text
Android / iOS / Web dashboard
              |
       Java Spring Boot API
              |
  PostgreSQL + Flyway migrations
              |
  Outbox / webhook inbox / audit log
              |
 Future provider adapters and workers
              |
 WhatsApp | Messenger | AI provider | courier | payment provider
```

Main packages under `src/main/java/lk/crm/api/`:

- `tenant`, `security`, `team` — identity, tenant context, sessions, and roles
- `customer`, `identity`, `customernote` — CRM data and channel mapping
- `conversation`, `message`, `webhook` — conversations, messages, inbox, signatures
- `catalog`, `media` — generic catalog, variants, and private media
- `order`, `billing`, `outbox`, `audit` — commerce lifecycle and durable events
- `business`, `knowledge`, `ai` — business knowledge and mock AI
- `channel` — provider-neutral connection metadata
- `system` — health and request correlation

Migrations are in `src/main/resources/db/migration/` and currently run from `V1` through `V27`. Add a new migration; do not edit an already-applied migration in a shared environment. Inventory balances, movement ledger, and order reservation/release are implemented; reconciliation and operational stock-adjustment workflows remain to be hardened for production.

## Local development

Project path: `D:\Development\CRM`

Required tools:

- Java 17: `C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot`
- Maven: `C:\mvn\bin\mvn.cmd`
- Docker Desktop for PostgreSQL

Start PostgreSQL:

```powershell
cd D:\Development\CRM
docker compose up -d postgres
```

Run tests:

```powershell
cd D:\Development\CRM
& 'C:\mvn\bin\mvn.cmd' test
```

Run the API:

```powershell
cd D:\Development\CRM
& 'C:\mvn\bin\mvn.cmd' spring-boot:run
```

Local defaults use PostgreSQL database `crm`, username `crm`, password `crm`, and port `8080`. Override with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `PORT`. Media uses `MEDIA_ROOT` or `var/media`; local media is ignored by Git.

Register a local test tenant:

```powershell
curl.exe -X POST http://localhost:8080/api/v1/tenants `
  -H "Content-Type: application/json" `
  -d '{"businessName":"Demo Store","currency":"LKR","ownerName":"Demo Owner","ownerEmail":"owner@example.test","password":"local-test-password-123"}'
```

Login:

```powershell
curl.exe -X POST http://localhost:8080/api/v1/auth/login `
  -H "Content-Type: application/json" `
  -d '{"email":"owner@example.test","password":"local-test-password-123"}'
```

Use the returned bearer token for protected endpoints. Local data must use `.test` email addresses and fake values only.

## Important API areas

- `/api/v1/tenants` — local registration and mock invoice
- `/api/v1/auth/login`, `/refresh`, `/logout` — session lifecycle
- `/api/v1/team-members` — owner/admin team members
- `/api/v1/customers`, `/search`, `/page` — tenant customers
- `/api/v1/customers/{id}/channel-identities` and `/notes` — CRM details
- `/api/v1/catalog/products`, `/search`, `/page` — generic products
- `/api/v1/catalog/products/{id}/variants` — generic variants
- `/api/v1/catalog/products/{id}/media` — private media
- `/api/v1/conversations` and `/api/v1/conversations/{id}/messages` — conversations
- `/api/v1/orders` — server-priced draft orders
- `/api/v1/orders/{id}/submit-payment-review` — mock review submission
- `/api/v1/orders/{id}/payment-action/{action}` — mock approve/reject/refund transitions
- `/api/v1/business-profile` and `/versions` — profile versioning
- `/api/v1/business-knowledge/facts` — generic business facts
- `/api/v1/ai/preview` and `/api/v1/ai/usage` — mock AI preview and usage records
- `/api/v1/billing/invoices` — mock invoice listing/simulation
- `/api/v1/channel-connections` — provider metadata only, live disabled
- `/api/v1/test/webhooks/{channel}` — authenticated test inbox
- `/api/v1/audit-events` — tenant activity records

## Documentation

- [Product Requirements Document](docs/product-requirements-document.md)
- [Security and Reliability Blueprint](docs/security-reliability-blueprint.md)
- [Business Knowledge and AI Agent](docs/business-knowledge-ai-agent.md)
- [AI Provider and Billing Implementation](docs/ai-provider-billing-implementation.md)
- [UI/UX Requirements](docs/ui-ux-requirements.md)
- [Local Development](docs/local-development.md)

## Agent handoff instructions

1. Read this README, the PRD, and relevant module documentation before editing.
2. Run `& 'C:\mvn\bin\mvn.cmd' test` before and after changes.
3. Work inside `D:\Development\CRM`; do not create a parallel project.
4. Implement one coherent module at a time with migration, tenant authorization, tests, and documentation.
5. Preserve user changes. Do not use destructive Git commands or overwrite unrelated work.
6. Keep payment/provider integrations behind interfaces and feature flags. Do not connect OnePay, WhatsApp, Messenger, or a real AI provider without explicit approval.
7. Add tenant-isolation, duplicate/retry, invalid-state, secret/card-data, and failure-recovery tests where relevant.
8. Do not claim production readiness from a green unit-test run alone. Verify runtime, migrations, recovery, observability, and security gates at the required scope.
9. If a requirement is deferred, update the PRD status and explain why; do not silently remove it.

## Production-readiness statement

This repository is a progressing development foundation. It is not production-ready and does not promise permanent zero downtime. Before commercial launch, complete the security, privacy, provider, backup/restore, disaster recovery, load, mobile, CI/CD, and operational gates in the PRD.
