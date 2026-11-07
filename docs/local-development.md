# Local development

## Current status

The backend registration slice uses PostgreSQL and Flyway migrations. Payment is simulated. No OnePay endpoint, live card form, or real charge is enabled.

The GitHub Actions test job starts PostgreSQL 16 and runs database-backed security tests after applying all Flyway migrations. To run those tests locally, start the PostgreSQL service and set `CRM_PG_TEST_URL`, `CRM_PG_MIGRATION_USER`, and `CRM_PG_MIGRATION_PASSWORD` before `mvn test`; without `CRM_PG_TEST_URL`, PostgreSQL integration tests are skipped while unit tests still run.

## Start PostgreSQL

From `D:\Development\CRM`:

```text
docker compose up -d postgres
```

The compose stack creates a non-superuser `crm_app` role for API traffic and keeps `crm` as the local migration role. Tenant row-level security is applied by migration V41; the API role must remain `NOSUPERUSER` and `NOBYPASSRLS`. Existing PostgreSQL volumes are not reinitialized by Docker, so after updating the compose service, run `docker compose exec postgres /docker-entrypoint-initdb.d/10-app-role.sh` once to create/grant the application role and then restart the API. Do not delete the volume to apply this change; preserve its data and back it up first. `app_users` is also protected: login lookups temporarily scope access to one email, and bearer-session validation scopes access to the user ID from the validated session. Authenticated API requests use their resolved tenant context.

## Run the API

Maven is required:

```text
mvn spring-boot:run
```

The responsive web client is served by the same origin at `http://localhost:8080/`. It supports workspace registration, sign-in, tenant-scoped paginated lists, customer/product/draft-order creation, internal conversation message records, and manual payment review. A saved outbound message is not delivered to WhatsApp or Messenger; no channel provider is connected. Browser bearer tokens stay in memory, rotate on 401, and clear on sign-out or page reload. Incorrect email/password and inactive-account failures return the same generic response.

Run the browser API-client unit tests with Node.js:

```text
node --test web/api.test.mjs
```

The registration fee appears as a simulated `LKR 2,500` invoice. The web form does not collect card details or make real charges.

## Test registration

```text
curl -X POST http://localhost:8080/api/v1/tenants ^
  -H "Content-Type: application/json" ^
  -d "{\"businessName\":\"Demo Store\",\"currency\":\"LKR\",\"ownerName\":\"Demo Owner\",\"ownerEmail\":\"owner@example.test\",\"password\":\"local-test-password-123\"}"
```

The response creates an active tenant, a pending-verification tenant owner with a BCrypt password hash, and a simulated `LKR 2,500.00` registration invoice. It also returns the configured `LKR 2,000.00` monthly base fee. These are local test records only.

## Create a draft order for payment review

After creating a customer and product, create a server-priced draft order. The client sends product IDs and quantities only; the API reads current tenant-owned product prices and stores an order-line snapshot.

```text
curl -X POST http://localhost:8080/api/v1/orders ^
  -H "Authorization: Bearer YOUR_TOKEN" ^
  -H "Content-Type: application/json" ^
  -d "{\"customerId\":\"CUSTOMER_ID\",\"items\":[{\"productId\":\"PRODUCT_ID\",\"quantity\":1}]}"
```

Submit the draft to the manual/mock payment review queue:

```text
curl -X POST http://localhost:8080/api/v1/orders/ORDER_ID/submit-payment-review ^
  -H "Authorization: Bearer YOUR_TOKEN"
```

This does not charge a card and does not call OnePay.

Order creation also writes an `ORDER_CREATED` event to the transactional outbox in the same database transaction. Events support `PENDING` -> `PROCESSING` -> `PUBLISHED`, bounded exponential retry backoff, stale-worker lease recovery, and `DEAD_LETTER` after the configured attempt limit. The scheduled `OutboxWorker` is disabled by default. To enable polling, set `OUTBOX_WORKER_ENABLED=true` and provide an `OutboxEventHandler` bean; polling rotates its starting tenant between cycles and scopes each claim/ack transaction to that tenant's PostgreSQL RLS context. A real broker/provider publisher is not included, so enabling the worker without an application-supplied handler is a configuration error.

Internal event consumers can use `ConsumerInboxService.processOnce(tenantId, eventId, eventType, payload, handler)` to apply a database-only effect once for each tenant/event pair. The inbox receipt and handler's database writes commit in one transaction; failures roll both back so redelivery can retry, and replays with the same event ID but different type/payload are rejected. The consumer must run after setting the PostgreSQL tenant context. Do not call remote services inside the handler; write an outbox record in the same transaction for any external effect. This provides at-least-once delivery with idempotent database application, not exactly-once network delivery. CI integration tests verify tenant isolation, duplicate-event concurrency, and audit immutability. Broker integration remains pending.

Sensitive order and message changes also create immutable tenant-scoped records in `audit_events`, including the actor ID when the request is authenticated. Audit records are not used as a replacement for application state or payment records.

Read the latest tenant activity records with `GET /api/v1/audit-events` using the same bearer token.

Authenticated sessions now carry the persisted tenant role as a Spring authority. Owner/admin roles can review audit records; catalog writes require owner/admin/catalog-manager roles; order writes require owner/admin/sales-agent roles. Registration creates a tenant owner, and owner/admin users can manage same-tenant member roles and suspend/deactivate members. Suspended/deactivated members cannot log in or use existing sessions.

The generic `Explain My Business` profile is versioned whenever an owner/admin saves it. Use `GET /api/v1/business-profile/versions` to inspect snapshots and `POST /api/v1/business-profile/versions/VERSION/rollback` to create a new active snapshot from an earlier version. Profile fields remain tenant-configurable; no denim or other industry workflow is assumed.

Owner/admin users can provision a tenant team member with an allow-listed role:

```text
curl -X POST http://localhost:8080/api/v1/team-members ^
  -H "Authorization: Bearer YOUR_TOKEN" ^
  -H "Content-Type: application/json" ^
  -d "{\"fullName\":\"Catalog User\",\"email\":\"catalog@example.test\",\"password\":\"local-team-password-123\",\"role\":\"CATALOG_MANAGER\"}"
```

Update a member role or suspend/deactivate the member. The current user cannot modify their own membership, and suspension/deactivation revokes all active sessions:

```powershell
curl -X PATCH http://localhost:8080/api/v1/team-members/USER_ID ^
  -H "Authorization: Bearer $token" -H "Content-Type: application/json" ^
  -d "{\"status\":\"SUSPENDED\"}"
```

Link a provider-neutral channel identity to a tenant customer:

```text
curl -X POST http://localhost:8080/api/v1/customers/CUSTOMER_ID/channel-identities ^
  -H "Authorization: Bearer YOUR_TOKEN" ^
  -H "Content-Type: application/json" ^
  -d "{\"channel\":\"TEST\",\"externalIdentityId\":\"external-user-1\",\"displayName\":\"Test customer\"}"
```

## Test durable webhook acceptance

Provider-neutral test events can be accepted into the tenant-scoped inbox. This route is authenticated and intentionally does not represent a live WhatsApp or Messenger webhook. Repeating the same channel and external event ID returns the original inbox record.

```text
curl -X POST http://localhost:8080/api/v1/test/webhooks/test ^
  -H "Authorization: Bearer YOUR_TOKEN" ^
  -H "Content-Type: application/json" ^
  -d "{\"externalEventId\":\"test-event-1\",\"payload\":\"{\\\"type\\\":\\\"message\\\"}\"}"
```

## Add a generic conversation message

Messages are tenant-scoped and can be inbound or outbound. A provider's external message ID is optional, but when supplied it is used to return the existing record on retry instead of creating a duplicate.

```text
curl -X POST http://localhost:8080/api/v1/conversations/CONVERSATION_ID/messages ^
  -H "Authorization: Bearer YOUR_TOKEN" ^
  -H "Content-Type: application/json" ^
  -d "{\"direction\":\"INBOUND\",\"messageType\":\"TEXT\",\"body\":\"Hello\",\"externalMessageId\":\"provider-event-1\"}"
```

## Test login

```text
curl -X POST http://localhost:8080/api/v1/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"email\":\"owner@example.test\",\"password\":\"local-test-password-123\"}"
```

The response includes an expiring bearer token for protected API calls. Store only the token hash on the server; never log the raw token.

Rotate a valid token or revoke it immediately:

```text
curl -X POST http://localhost:8080/api/v1/auth/refresh -H "Authorization: Bearer YOUR_TOKEN"
curl -X POST http://localhost:8080/api/v1/auth/logout -H "Authorization: Bearer YOUR_TOKEN"
```

Billing is still mock-only. Owners/admins can list invoices with `GET /api/v1/billing/invoices`, create the current tenant's idempotent `LKR 2,000.00` platform invoice with `POST /api/v1/billing/invoices/monthly`, and simulate a test state with `POST /api/v1/billing/invoices/INVOICE_ID/simulate` and body `{"status":"SIMULATED_PAID","providerEventId":"test-event-1"}`. Allowed states are `SIMULATED_PAID`, `SIMULATED_FAILED`, and `SIMULATED_REFUNDED`; repeated delivery of the same tenant-scoped `providerEventId` is idempotent, and refunds require a simulated paid invoice. No card or live provider request is made.

After the registration invoice is simulated as paid, owners/admins can activate the mock Starter subscription with `POST /api/v1/billing/subscription/activate`, inspect it with `GET /api/v1/billing/subscription`, read feature access with `GET /api/v1/billing/subscription/entitlements`, or cancel it with `POST /api/v1/billing/subscription/cancel`. These endpoints do not charge a card.

Payment-review order transitions are also mock/manual only. Use `POST /api/v1/orders/ORDER_ID/payment-action/APPROVE`, `REJECT`, `REQUEST_REFUND`, or `APPROVE_REFUND` with an optional body such as `{"reason":"receipt checked","paymentReference":"mock-event-1","paymentEvidenceNote":"Owner reviewed receipt"}`. Only non-sensitive provider/event references are stored; raw card-like numbers are rejected. Invalid transitions return `409`; each valid action creates an audit event and outbox event without charging or refunding a card.

## Test the configurable AI preview

The preview is deliberately mock-only. It detects Sinhala, Tamil, or English, reads the current tenant's generic business profile, and returns a suggestion that must be reviewed before sending. It does not call an external AI provider or create a charge; it records a tenant-scoped `ESTIMATED` usage event with zero mock cost for audit and future billing calculations. `GET /api/v1/ai/usage/summary` returns current UTC billing-period input/output units and mock estimated cost. Owner/admin users can inspect or update `GET/PUT /api/v1/ai/control` with `enabled`, `killSwitch`, and a monthly `monthlyUnitLimit` (zero means unlimited). The limit is enforced against recorded input/output units before a preview is created.

Owners/admins can finalize a billing period once with `POST /api/v1/ai/usage/finalize/YYYY-MM`. The resulting immutable record is tenant-scoped and idempotent; mock cost is currently zero until an approved AI unit price is configured. A monthly invoice exposes separate line items through `GET /api/v1/billing/invoices/INVOICE_ID/lines`: `BASE_SUBSCRIPTION` and, when finalized usage exists, `AI_USAGE`.

Add a global business fact with `POST /api/v1/business-knowledge/facts` using `{ "category": "FAQ", "factKey": "returns", "factValue": "...", "language": "en" }`, or link it to a product by including `productId`. Retrieve active global and matching product facts with `GET /api/v1/business-knowledge/facts/relevant?productId=PRODUCT_ID&language=si&query=size&limit=25`; only products in the authenticated tenant are accepted. English facts are included as fallback for another requested language. `GET /api/v1/business-knowledge/facts/products/PRODUCT_ID/context?language=si` returns the current catalog price, product/variant availability, tracked available quantities, attributes, and relevant business facts in one tenant-scoped response. Facts can be listed or archived with `POST /api/v1/business-knowledge/facts/FACT_ID/archive`. The test-mode AI preview accepts an optional `productId` and returns the current catalog context and active facts as explicit sources; it does not call an external AI provider.

Channel connections currently store only a provider account ID and a secret-manager reference. Owners/admins can create a test-mode connection with `POST /api/v1/channel-connections` and rotate its reference/update status with `PATCH /api/v1/channel-connections/CONNECTION_ID`; `liveEnabled` remains false and no provider API call is made. Never send a raw WhatsApp/Messenger token in `credentialReference`.

The backend includes a provider-neutral HMAC-SHA256 verifier for future signed webhook ingress. Inbox events now support `PENDING`/`PROCESSING`/`RETRY`/`PROCESSED`/`DEAD_LETTER` with stale-worker recovery and a `dispatchBatch(...)` handler boundary. Live routes must load the provider secret from a secret manager, verify the raw request body before parsing it, persist the inbox event, and only then acknowledge it. The current `/api/v1/test/webhooks/*` route remains authenticated test mode.

Each API response now includes an `X-Request-Id` correlation ID. A safe incoming ID is preserved; unsafe or missing IDs are replaced with a generated UUID and placed in the logging MDC as `requestId`. The API also sends restrictive CSP, frame, and referrer headers.

API failures use a consistent JSON envelope with `timestamp`, `status`, `error`, `message`, `requestId`, and `fieldErrors`. Unexpected server exceptions return a generic message; internal stack traces are not sent to clients.

Tenant-scoped search endpoints are available at `GET /api/v1/customers/search?q=...` and `GET /api/v1/catalog/products/search?q=...`. Both cap results at 50 records and apply the tenant filter in the repository query.

Paginated views are available at `/api/v1/customers/page`, `/api/v1/catalog/products/page`, and `/api/v1/conversations/page` with `page` and `size` parameters. Page size is capped at 100.

Catalog products now accept optional `sku` and `availabilityStatus` values (`IN_STOCK`, `OUT_OF_STOCK`, `PREORDER`, or `UNAVAILABLE`). Orders cannot be created for `OUT_OF_STOCK` or `UNAVAILABLE` products, and order lines preserve the product SKU snapshot.

Product variants can be added with `POST /api/v1/catalog/products/PRODUCT_ID/variants` and listed with `GET` on the same path. Variants support a generic name, unique tenant SKU, optional price override, availability, and custom JSON attributes.

Order items may include an optional `variantId`. The API verifies that the variant belongs to the selected tenant product, uses its price override when present, and stores the selected variant ID/name/SKU snapshot. Unavailable variants cannot be ordered.

Inventory adjustments use `POST /api/v1/inventory/adjust` with `productId`, optional `variantId`, non-zero `delta`, `reason`, and optional `referenceId`. The current balance cannot become negative, and each adjustment is recorded in the movement ledger. Order creation reserves tracked stock; payment rejection releases it; payment approval consumes the reservation; and approved refunds return it to stock. Reconciliation and operational stock-adjustment workflows still need production hardening.

Read current tenant-scoped stock balances with `GET /api/v1/inventory/balances` or filter by product with `?productId=PRODUCT_ID`. Each balance exposes `onHand`, `reserved`, and derived `available` stock.

Customer tags and assignment can be updated with `PATCH /api/v1/customers/CUSTOMER_ID` using `{ "tags": ["vip", "wholesale"], "assignedUserId": "USER_ID" }`. The assigned user must belong to the same tenant.

The same update supports generic communication preferences, for example `{ "communicationPreferences": { "whatsappMarketing": false, "emailUpdates": true } }`. The API stores these as tenant-owned JSON metadata; provider-specific consent enforcement remains required before live channel activation.

Conversations support tenant-configurable labels and basic status with `PATCH /api/v1/conversations/CONVERSATION_ID`, for example `{ "labels": ["priority", "needs_review"], "status": "SNOOZED" }`. Allowed statuses are `OPEN`, `CLOSED`, and `SNOOZED`. Internal operator notes use `GET/POST /api/v1/conversations/CONVERSATION_ID/notes`; notes are tenant-scoped and creation is audited. These are generic CRM annotations, not a fixed denim or other industry workflow.

Conversation search uses `GET /api/v1/conversations/search?query=priority&status=OPEN&channel=WHATSAPP&limit=50`. It is tenant-scoped and searches channel, status, label JSON, and message body with a maximum of 100 results.

Privacy request tracking is available to owners/admins at `GET/POST /api/v1/privacy/data-rights` and `PATCH /api/v1/privacy/data-rights/REQUEST_ID`. Request types are `EXPORT`, `CORRECTION`, and `DELETION`; every create request requires an idempotency key. Legal hold blocks completion, and deletion execution remains intentionally disabled until retention/legal requirements and an approved executor are defined.

For large tenants, use `GET /api/v1/orders/page?page=0&size=50`; page size is capped at 100 and all results remain tenant-scoped.

Actuator metrics include bounded `crm.http.errors`, `crm.outbox.*`, `crm.ai.blocked`, and `crm.billing.events` counters. They deliberately do not use tenant IDs or message content as metric labels; production dashboards and alert ownership remain deployment work.

Outbound message delivery state starts at `QUEUED` and can move through `SENT` to `DELIVERED`, or to `FAILED`/`UNKNOWN`. Operators or a future provider worker can update it with `PATCH /api/v1/conversations/CONVERSATION_ID/messages/MESSAGE_ID/delivery-status` and `{ "status": "SENT" }`; terminal states cannot be silently moved backwards.

```text
curl -X POST http://localhost:8080/api/v1/ai/preview ^
  -H "Authorization: Bearer YOUR_TOKEN" ^
  -H "Content-Type: application/json" ^
  -d "{\"message\":\"මට product එකේ විස්තර එවන්න\"}"
```

The eventual provider adapter should replace this service behind the same boundary, while keeping tenant configuration, approval controls, usage metering, and payment integration separate.

## Test private product media

Product media is stored under the private `MEDIA_ROOT` directory (default `var/media`), never under the web static directory. Uploads are limited to 25 MB and currently allow JPEG, PNG, WebP, MP4, and PDF. Each upload is recorded as `PENDING_SCAN` with a SHA-256 digest and cannot be downloaded until marked `CLEAN`. Authorized reviewers or a future scanner can use `PATCH .../media/MEDIA_ID/scan-status` with `CLEAN`, `QUARANTINED`, or `SCAN_FAILED`; quarantined files cannot be directly released. Malware scanner and object-storage adapters remain production-hardening tasks.

```text
curl -X POST http://localhost:8080/api/v1/catalog/products/PRODUCT_ID/media ^
  -H "Authorization: Bearer YOUR_TOKEN" ^
  -F "file=@product.png;type=image/png"
```

## Safety rules

- Keep `crm.payment.live-enabled=false` during development.
- Use only `.test` email addresses and generated demo data.
- Do not put real card details, API keys, or production database credentials in local files.
- Do not connect OnePay until the product owner explicitly requests it.
