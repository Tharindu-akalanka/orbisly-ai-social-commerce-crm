# AI Social Commerce CRM — Product Requirements Document

**Document status:** Draft for build kickoff  
**Product status:** Requirements consolidated; payment gateway integration intentionally deferred  
**Target platforms:** Android, iOS, and responsive web  
**Product type:** Multi-tenant SaaS mobile CRM  
**Primary objective:** Production-ready product suitable for commercial sale  
**Last updated:** 2026-11-04

## 1. Product vision

Build a trustworthy, secure, robust AI Social Commerce CRM that allows businesses to manage social conversations, products, orders, payments, delivery, reviews, subscriptions, and customer relationships from Android and iOS.

The platform must support official WhatsApp Business Platform and Facebook Messenger integrations, while remaining maintainable and replaceable as providers, APIs, regulations, infrastructure, and AI models change.

The system must be designed for continuous operation, but the product must not promise zero downtime for 30 years. The engineering goal is measurable availability, safe degradation, durable data, rapid detection, tested recovery, and long-term maintenance.

## 2. Product goals

### Must achieve

- Give each business a secure, isolated workspace.
- Connect approved official WhatsApp Business Platform and Facebook Messenger accounts.
- Centralize conversations, customers, products, orders, payments, fulfillment, reviews, and subscriptions.
- Automate useful work without allowing automation to create unsafe or irreversible business effects without controls.
- Support human review for payments, uncertain image matches, refunds, moderation, and high-risk actions.
- Make external-provider failures visible and recoverable rather than silently losing work.
- Provide auditability for security, operational, financial, and administrative actions.
- Make the core platform portable enough to replace vendors and providers.

### Must not do

- Never allow one tenant to access another tenant’s data.
- Never trust client-supplied tenant IDs, payment results, or provider events without server validation.
- Never store provider secrets or payment card data in application logs or ordinary tables.
- Never make AI the sole authority for a payment, refund, identity decision, or irreversible order action.
- Never silently drop messages, webhooks, orders, payments, media, or subscription events.

## 3. Users and roles

### Platform roles

| Role | Responsibilities | Default status |
|---|---|---|
| Platform owner | Product, billing, platform configuration | Proposed |
| Platform support | Tenant support with restricted, audited access | Proposed |
| Security operator | Incident response, access reviews, secret rotation | Proposed |
| Reliability operator | Monitoring, deployment, recovery, capacity | Proposed |

### Tenant roles

| Role | Responsibilities | Default status |
|---|---|---|
| Tenant owner | Workspace, billing, integrations, members, exports | Required |
| Tenant admin | Configuration, catalog, orders, reports, members | Required |
| Sales/support agent | Conversations, customers, orders, follow-ups | Required |
| Order reviewer | Payment, fulfillment, refund, exception review | Required |
| Catalog manager | Products, inventory, prices, media | Required |
| Content/review moderator | Reviews, abuse flags, moderation | Required |
| Read-only analyst | Reports and permitted records without mutation | Required |

### Authorization rules

- Access is deny-by-default and granted by tenant membership plus role permissions.
- A user may belong to multiple tenants but must actively operate within one selected tenant context.
- Platform support access to tenant data requires explicit reason, time limit, approval where appropriate, and an audit record.
- High-impact actions require step-up authentication and may require a second reviewer: refunds, payout changes, token rotation, bulk deletion, data export, and disabling security controls.

## 4. Scope and release boundaries

### Release 1 — secure commerce foundation

Identity, tenant management, roles, catalog, private media, customers, conversations, orders, payment review, audit log, basic notifications, secure mobile navigation, and a responsive web dashboard.

### Release 2 — official channel integrations

WhatsApp Business Platform and Facebook Messenger account connection, inbound/outbound messages, verified webhooks, durable processing, retries, delivery status, templates where applicable, and reconciliation.

### Release 3 — operations and intelligence

Python image matching, courier tracking, reviews/moderation, subscription entitlements, analytics, automation rules, and advanced operational dashboards.

### Explicitly out of initial scope

- Building an unofficial WhatsApp client or bypassing provider controls.
- Storing raw payment card numbers or sensitive authentication data.
- Fully autonomous refunds, financial decisions, or unreviewed high-impact customer actions.
- Guaranteeing uninterrupted service for decades without maintenance.
- Supporting every courier, payment provider, country, language, or tax regime in the first release.

## 5. Functional requirements

Status values: `Required`, `Proposed`, `Blocked`, `Deferred`, `Done`. No requirement is `Done` until its acceptance criteria and evidence are complete.

### Recommended first commercial plan

**Plan name:** Orbisly Starter  
**One-time registration fee:** `LKR 2,500` when the tenant activates the account  
**Mandatory monthly base subscription:** `LKR 2,000` per month from the first monthly billing date  
**AI billing:** Usage-based, charged in arrears on the next billing cycle  
**Payment method:** One saved provider tokenized card/payment method  
**AI safety:** Monthly usage limit, spend alert, and automatic AI pause when the limit is reached  
**Core CRM access:** Remains available during AI pause or payment grace period, subject to the published account policy

This plan is recommended for the first release because the customer pays a one-time registration fee, a predictable mandatory monthly base amount, and an additional amount only when AI features are actually used. Taxes, AI unit prices, included usage, limits, billing date, and grace period must be configured before launch.

### End-user payment flow

1. The user opens the app and creates an account.
2. The user enters business details and personal/user details.
3. The app shows the Orbisly Starter plan, the one-time `LKR 2,500` registration fee, the mandatory `LKR 2,000` monthly base price, AI usage pricing, limits, billing date, and terms before payment.
4. The user adds a card through the payment provider’s secure checkout. The app never receives or stores raw card details.
5. The provider confirms the payment method. The app shows a final confirmation screen before activating the paid plan.
6. The one-time `LKR 2,500` registration fee is charged once on activation. The user receives an invoice/receipt and can view it in Billing.
7. While using AI features, the app shows current estimated AI usage and spend. The user can set a lower personal spend limit where supported.
8. At the end of the billing period, AI usage is finalized and displayed as itemized line items.
9. At each monthly billing date, the system automatically charges the saved payment method for the mandatory `LKR 2,000` base subscription plus the finalized previous-period AI usage.
10. The user can view invoices, usage details, payment status, card replacement, cancellation, refunds/credits where applicable, and failed-payment actions.

The user must see these amounts separately: base subscription, AI usage, tax/fees, credits/refunds, total, currency, billing period, and payment status. No automatic charge may be hidden behind a generic “AI payment” label.

### Recommended initial payment provider plan

**Implementation status:** Deferred by product owner. Do not connect OnePay or any live payment gateway during the current development/testing phase. Build the billing domain, invoice calculations, usage metering, payment states, and provider adapter contract behind a feature flag using a mock/sandbox payment service only. Enable the real provider only after explicit product-owner instruction.

**Primary provider:** OnePay Sri Lanka, using its **Essential Plan**, subject to merchant onboarding, contract review, and live-environment verification.

| OnePay plan | Monthly fee | Processing fee | Automated card charging | Monthly limit | Fit for this CRM |
|---|---:|---:|---|---:|---|
| Standard | LKR 499 | 3.50% | Not shown | LKR 100,000 | Too limited for the planned SaaS billing flow |
| Essential | LKR 799 | 3.25% | Yes — Card On File | LKR 600,000 | Recommended initial plan |
| Elevate | LKR 2,999 | 2.75% | Yes — Card On File | LKR 2,250,000 | Upgrade when volume requires it |
| Premier | LKR 5,999 | 2.50% | Yes — Card On File | Unlimited | Future high-volume option |

The OnePay Essential Plan appears cheaper and sufficient for the first release because OnePay publishes automated Card-on-File charging, API/SDK access, team access, major card/Google Pay acceptance, and a LKR 600,000 monthly payment limit for this plan. OnePay’s developer documentation also describes tokenized fixed billing and variable billing, which matches the CRM’s monthly base plan plus AI-usage model.

Budget separately for the published setup fee, MDR/processing fee, any Card-on-File tokenization fee, foreign-currency fee, premium-card fee, refunds/chargebacks, and payout/settlement rules. These provider costs are separate from the customer’s Orbisly subscription price.

At the published rates, OnePay Essential is the better starting point for expected early volume. It should be upgraded only when the LKR 600,000 monthly limit, supported currencies, provider features, or transaction economics require it. OnePay’s merchant documentation indicates that merchant-initiated recurring/variable charges require account-level enablement and written customer permission, so this must be completed before paid launch.

**Integration decision:** Use OnePay-hosted/tokenized card collection and the OnePay Card-on-File API. The CRM stores only OnePay merchant/customer/payment-token/invoice references and provider status metadata. The CRM must not store raw card numbers, CVV, full track data, or payment-page secrets. Record tokenization charges, MDR, foreign-currency fees, refunds, and settlement fees separately in the billing ledger.

**Current development rule:** The app shall not request real card details, create live charges, call live OnePay endpoints, or send real payment notifications. Test mode shall use deterministic fake payment methods and simulated success, failure, retry, refund, cancellation, duplicate callback, and webhook scenarios. The UI shall clearly label simulated payments as test payments.

**Required provider verification before implementation is marked complete:**

- Confirm the business entity and bank account are eligible for PayHere merchant onboarding.
- Confirm Lite plan support for recurring base-plan charges and variable AI usage charges/pre-approvals in the live environment.
- Confirm OnePay Essential’s current per-payment/monthly limits, processing rate, monthly fee, Card-on-File/tokenization fee, settlement terms, supported currencies, merchant eligibility, and account-level MIT enablement are sufficient for expected CRM subscription volume.
- Confirm supported currencies, international cards, refunds, chargebacks, failed-payment retries, webhooks, settlement timing, and tax/receipt requirements.
- Confirm whether a variable next-cycle amount can be charged through the chosen API flow; if not, generate an invoice and obtain a new authorized payment action without storing card data.
- Complete sandbox tests for first payment, recurring payment, variable usage charge, duplicate callback, failed payment, retry, cancellation, refund, credit, and dispute.

**Fallback candidates:** Keep a second provider adapter boundary so another Sri Lankan gateway can be added without changing the billing domain. Do not hard-code PayHere-specific IDs or statuses into orders, subscriptions, or entitlements.

### FR-001 Identity and access — Required

The system shall support account registration/invitation, login, logout, session management, password reset, email/phone verification as configured, MFA for tenant administrators and platform operators, refresh-token rotation, session listing, session revocation, and account deactivation.

**Acceptance criteria:** A revoked session cannot access protected APIs; refresh-token reuse is detected; privileged actions require step-up authentication; authentication and authorization events are audited.

### FR-002 Tenant management — Required

The system shall allow creation, suspension, configuration, member invitation, role assignment, plan assignment, tenant deletion request, export request, and tenant-level settings.

**Acceptance criteria:** Every tenant-owned record is scoped to a tenant; cross-tenant negative tests pass for APIs, jobs, exports, search, files, caches, and queues.

### FR-003 Tenant isolation — Required / Security gate

All tenant data shall be isolated using application authorization and PostgreSQL Row-Level Security where applicable. Tenant context shall be derived server-side from the authenticated identity.

**Acceptance criteria:** A tenant cannot read, mutate, search, infer, export, or delete another tenant’s data even when IDs, filters, pagination, cache keys, job payloads, media paths, or webhook values are manipulated.

### FR-004 Customer and contact management — Required

The system shall maintain customer profiles, consent/communication preferences, channel identities, tags, notes, conversation history, order history, assigned agent, and last interaction status.

**Acceptance criteria:** Duplicate channel identities are detected or linked safely; sensitive fields are access-controlled; deletion/export follows retention and legal-hold rules.

### FR-005 Product catalog — Required

The system shall support products, variants, SKU, price, currency, availability, stock status, descriptions, categories, tags, attributes, media, visibility, and tenant-specific catalog settings.

**Acceptance criteria:** Prices use integer minor units plus currency; changes are auditable; unavailable products cannot be silently sold; historical order lines retain the original description and price.

### FR-006 Product media — Required

The system shall support secure upload, validation, malware scanning, image metadata, thumbnails, private storage, signed temporary URLs, replacement, archival, and lifecycle deletion.

**Acceptance criteria:** Unsupported types, oversized files, malformed files, and unsafe uploads are rejected or quarantined; media URLs expire; object storage is not publicly writable.

### FR-007 Social channel connections — Required for Release 2

The system shall connect and manage official WhatsApp Business Platform and Facebook Messenger accounts using provider-approved authorization and permissions. It shall show connection state, account identity, permission status, token expiry/health, and disconnect/rotation controls.

**Acceptance criteria:** Credentials are never shown after initial setup; disconnected or expired accounts stop sends safely; provider errors are actionable; provider account mapping cannot cross tenants.

### FR-008 Unified conversations — Required for Release 2

The system shall show inbound and outbound messages, attachments, timestamps, delivery/read status when available, channel, customer, assignment, labels, internal notes, search, and conversation state.

**Acceptance criteria:** A message is not duplicated when a provider retries; outbound send status distinguishes queued, sent, delivered, failed, and unknown; provider outages expose pending status.

### FR-009 Webhook processing — Required / Reliability gate

The system shall verify webhook signatures, validate payload limits, map provider accounts to tenants, write a durable inbox record, acknowledge only after durable acceptance, process asynchronously, retry transient errors, dead-letter poison events, and support audited replay.

**Acceptance criteria:** Duplicate, delayed, out-of-order, invalid, and replayed events are tested; unique constraints prevent duplicate business effects; reconciliation detects missed provider events.

### FR-010 AI-assisted image matching — Required for Release 3

The Python service shall accept approved media references, compare product/customer-submitted images against tenant catalog data, return confidence and candidate matches, preserve model/version metadata, and allow human confirmation or rejection.

**Acceptance criteria:** Low-confidence results require review; the service cannot access another tenant’s media; malicious files are isolated; the core order flow remains usable if the service is unavailable; results are explainable enough for operator review.

### FR-010A Multilingual AI conversation assistant — Required for Release 3

The system shall use an external AI provider API through a backend-only provider adapter to understand inbound customer messages in supported languages and generate an appropriate reply, translation, summary, classification, or next action. The assistant shall work with messages received from WhatsApp Business Platform, Facebook Messenger, and the CRM web/mobile inbox.

The assistant shall:

- Detect or accept the customer’s language and preserve the customer’s preferred language in the conversation profile.
- Understand multilingual text, spelling variation, colloquial language, mixed-language messages, and supported media/transcripts where enabled.
- Use only authorized tenant context: catalog, prices, availability, business policies, order state, delivery information, approved FAQs, and conversation history.
- Return a structured result containing detected language, intent, confidence, suggested reply, citations/source records where available, safety flags, model/provider, and usage metadata.
- Support modes: suggestion-only, agent approval before send, and explicitly configured low-risk auto-reply.
- Never independently approve refunds, confirm payment, change prices, promise unavailable stock, expose another customer’s data, or perform an irreversible action.
- Escalate low-confidence, abusive, sensitive, payment approval/refund decisions, complaint, legal, medical, or ambiguous messages to a human agent. Routine approved bank instructions and slip collection may be automated; payment acceptance requires an authorized reviewer.
- Preserve the original customer message and the generated suggestion separately; never overwrite customer content.
- Allow the agent to edit, reject, regenerate, translate, or send the reply in the detected/preferred language.
- Continue core CRM operation if the AI provider is unavailable by showing a manual-reply path and a clear pending/error status.

**Acceptance criteria:** A customer can send messages in supported languages and receive an appropriately localized approved reply; tenant data is not sent to the wrong provider account; API keys never reach mobile/web clients; every AI request has a tenant, conversation, usage, cost, and model record; duplicate webhook/event retries do not create duplicate AI charges or duplicate outbound replies; low-confidence and high-risk cases require human approval.

### FR-010B AI provider usage and cost billing — Required for paid AI features

The platform shall treat the AI provider as a platform-side infrastructure dependency and charge the tenant through the CRM billing system, not by exposing the AI provider’s API key or asking each tenant to manage a separate provider account in the first release.

The flow shall be:

1. The platform owner creates and secures the AI provider account and API credential in a managed secret store.
2. The backend calls the AI provider through an adapter; mobile apps, browsers, tenants, and channel webhooks never receive the provider credential.
3. Each request records tenant, feature, provider, model, input/output usage units, cached usage where applicable, request ID, response status, timestamp, and calculated unit cost.
4. The system shows estimated AI spend and usage to the tenant in near real time, with configurable per-tenant daily/monthly limits and alerts.
5. At billing-period close, usage is finalized exactly once and converted into itemized invoice lines.
6. The next OnePay charge includes the next base subscription plus the finalized previous-period AI usage, using the approved Card-on-File/MIT flow.
7. If the AI provider fails, usage cannot be measured, the tenant limit is reached, or payment is delinquent, the system pauses AI automation safely while keeping manual CRM and order workflows available.

The platform shall support a configurable markup or pass-through pricing policy, minimum charge/rounding rules, free included usage if offered, credits, refunds, abuse protection, and a maximum-cost guard per request. The pricing policy must be visible before the tenant enables paid AI features.

**Acceptance criteria:** Provider credentials are secret-managed and never logged; AI cost can be reproduced from immutable usage records; provider invoices can be reconciled to tenant usage; duplicate/retried requests do not double-charge; budget limits stop new AI calls safely; the tenant sees understandable usage and invoice line items; OnePay payment failure does not delete data or silently continue unlimited AI spending.

### FR-010C Explain My Business — Required for Release 3

The system shall provide a guided tenant setup feature where a business owner explains the business to the AI agent using structured forms, configurable custom fields, approved answers, policies, product facts, optional size charts, delivery rules, links, languages, tone, escalation rules, optional actions, and response examples. This shall create a tenant-scoped, versioned knowledge and policy configuration rather than unrestricted model training. The platform shall not hard-code a denim, retail, delivery, or other industry-specific workflow.

The system shall support a draft, test, review, publish, rollback, and archive lifecycle. Live replies shall use only the latest published knowledge version and current authoritative catalog, price, stock, delivery, and order records.

For a denim seller, the configurable catalog can include product photos/catalog links, price, quality/fabric, waist and length, size chart, measurement instructions, delivery charge, page links, and Sinhala/Tamil/English replies. Those are example tenant fields, not mandatory platform fields. The agent follows the tenant’s configured rules and hands off payment, refund, complaint, uncertain data, and order-changing actions according to the tenant’s enabled policy.

**Acceptance criteria:** A non-technical owner can configure and test the agent without writing prompts; answers cite the current tenant facts used; knowledge is isolated by tenant; stale/unpublished facts are not used; multilingual replies preserve intent; low-confidence and high-risk cases require human approval; every recommendation records tenant, knowledge version, source records, language, confidence, usage, cost, and approval state.

### FR-010D Configurable catalog and business rules — Required

The system shall provide a generic catalog model for products or services with tenant-defined attributes, variants, media, links, availability, pricing rules, delivery rules, customer instructions, and optional actions. The core application shall not require a fixed sequence of business steps. Each tenant can enable only the actions it needs, such as answer-only, send a link, collect configured fields, create a draft order, calculate a fee, or request human approval.

**Acceptance criteria:** A tenant can create a catalog without denim-specific fields; a denim tenant can add waist/length/quality fields; another business can add completely different fields; AI answers use current catalog data; optional rules can be published, rolled back, or disabled without code changes; no tenant can access another tenant’s catalog or rules.

### FR-011 Cart and order management — Required

The system shall support draft carts, order creation, line items, quantities, discounts where configured, shipping details, taxes/fees where configured, totals, status history, notes, customer communication, cancellation, exception handling, and immutable order snapshots.

**Acceptance criteria:** Order transitions follow an explicit state machine; totals are recomputed server-side; duplicate create requests are idempotent; an order never disappears when a downstream provider fails.

### FR-012 Payment review — Required

The system shall support payment-provider references, payment status, verification evidence, manual review, approval/rejection, refund request, refund review, reconciliation, and payment audit history without storing raw card data.

**Acceptance criteria:** Client-side payment success cannot alone mark an order paid; callbacks are verified; refunds require permission and audit evidence; mismatches enter `needs_review` rather than being silently resolved.

### FR-013 Courier and fulfillment tracking — Required for Release 3

The system shall support fulfillment records, courier provider mapping, tracking number, status timeline, last-known status, retry/reconciliation, and manual update with audit trail.

**Acceptance criteria:** Provider downtime shows last-known status and timestamp; tracking updates are idempotent; an unknown state never falsely becomes delivered.

### FR-014 Reviews and moderation — Required for Release 3

The system shall collect reviews linked to customer/order/product where available, support rating/text/media, report abuse, moderation states, moderator actions, response, and audit history.

**Acceptance criteria:** Moderation permissions are enforced; reported content is retained according to policy; automated flags are advisory and reviewable; deleted content follows retention/legal-hold rules.

### FR-015 Subscriptions, plans, and entitlements — Required

The system shall support a paid monthly platform plan, configurable plan pricing, billing-provider customer/payment-method references, subscription status, renewal/cancellation, grace period, feature entitlements, usage limits, invoices/receipts references, and reconciliation.

The initial commercial model shall support:

1. During registration, the business provides business details and the user provides account details.
2. The tenant owner adds a payment card through a provider-hosted or provider-controlled payment method flow. The CRM stores only a provider payment-method reference, never raw card number, CVV, or track data.
3. The tenant selects the new paid plan. The one-time registration fee is `LKR 2,500` on account activation. The first and every subsequent monthly billing date charges the mandatory `LKR 2,000` base subscription, subject to the payment provider’s authorization, invoice, tax, and proration rules.
4. AI feature usage is metered per tenant throughout the billing period. Usage records include feature, provider/model, units, unit price, currency, timestamp, tenant, and a deduplication key.
5. At the end of each billing period, AI usage is finalized and an itemized usage invoice/statement is generated. The amount becomes the usage charge for that period.
6. At each monthly billing date, the automatic charge shall include the mandatory `LKR 2,000` base plan plus the previous period’s finalized AI usage amount. Example: monthly charge = `LKR 2,000` base plan + previous month AI usage total.
7. The tenant owner can see current estimated AI spend, final usage, next invoice estimate, invoice line items, payment status, receipts, failed-payment status, and billing history.
8. AI usage must have configurable limits, alerts, optional approval thresholds, and a kill switch. If a limit is reached or payment risk is high, the platform shall stop or downgrade AI usage safely while leaving core CRM/order data available.
9. Billing must be idempotent. A retry, webhook duplicate, timeout, or app reinstall must not create a duplicate base-plan or AI usage charge.
10. Subscription, invoice, payment, refund, credit, payment-method, usage-finalization, and entitlement events must be reconciled against the billing provider.

**Acceptance criteria:**

- Registration cannot activate a paid plan without a successfully attached provider payment method and accepted billing terms.
- The first base-plan charge is created once and is visible with an invoice/reference.
- AI usage is recorded and finalized exactly once per tenant and billing period.
- A next-cycle invoice contains separate base-plan and AI-usage line items.
- Provider callbacks are signature-verified, durable, idempotent, and reconciled.
- Raw card data never enters CRM servers, logs, database, queue messages, media, or analytics.
- Failed payment follows an explicit retry and grace-period policy; core data is not deleted because of non-payment.
- Entitlements are derived from verified server state; expired payment does not cause destructive immediate data loss; plan limits are enforced fairly and visibly.

### FR-016 Notifications — Required

The system shall support in-app and configured push/email/SMS/channel notifications, preferences, templates, delivery status, retry, suppression, and auditability.

**Acceptance criteria:** Notifications do not expose more data than necessary; retries do not create uncontrolled duplicates; notification provider failure does not block core order writes.

### FR-017 Search, filters, and reporting — Required

The system shall provide tenant-scoped search and filters for customers, products, conversations, orders, payments, reviews, and operational statuses, plus basic reports for sales, order funnel, channel activity, and provider failures.

**Acceptance criteria:** Search results are tenant-scoped; permissions apply to indexed data; reports identify time zone and data freshness; analytics failure does not block transactions.

### FR-018 Audit and activity history — Required / Security gate

The system shall record actor, tenant, action, target, timestamp, correlation ID, source, outcome, and safe metadata for authentication, authorization failures, integrations, financial actions, exports, deletions, configuration, and privileged support access.

**Acceptance criteria:** Audit records are append-oriented, access-controlled, redacted, retained by policy, and available for incident investigation.

### FR-019 Data rights and retention — Required before public launch

The system shall support data inventory, retention policies, export, correction, deletion request, consent/communication preference, legal hold, processing status, and audit evidence for completion.

**Acceptance criteria:** Retention applies to primary data, media, logs, traces, webhook payloads, dead-letter queues, analytics copies, and backups according to documented policy; deletion is not performed while a legal hold applies.

### FR-020 Web client access — Required

The system shall provide a secure responsive web application for clients and tenant staff. The web client shall use the same versioned backend APIs, authorization rules, tenant isolation, audit events, billing flow, and feature entitlements as the Android and iOS applications.

The web client shall support:

- Secure sign-in, MFA, session listing, logout, and session revocation.
- Tenant selection for users who belong to multiple businesses.
- Dashboard, customers, conversations, catalog, media, orders, payment review, billing, reports, settings, and support workflows according to role permissions.
- Responsive layouts for desktop, tablet, and mobile browser sizes.
- Secure card setup through the payment provider’s hosted/tokenized flow; raw card details must never be handled by the web application.
- Upload validation, signed media URLs, safe downloads, pagination, search, empty states, loading states, errors, and pending states.
- Safe browser behavior: HTTPS only, secure cookies or approved token storage, CSRF protection where applicable, content-security policy, clickjacking protection, safe external links, and no secrets in browser storage or source bundles.

The web client shall not be a separate business-logic implementation. Business rules remain on the backend so web and mobile cannot diverge on permissions, prices, order states, billing, or tenant boundaries.

**Acceptance criteria:** A client can use the core CRM from a supported browser without installing the mobile app; web and mobile produce consistent results; browser refresh, expired sessions, network loss, duplicate submits, and unauthorized URLs are handled safely; automated tests prove tenant and role isolation through web routes and APIs.

### FR-021 Original mobile-first UI — Required

The system shall provide an original, accessible, mobile-first interface for onboarding, authentication, dashboard, conversations, customers, catalog, orders, billing, AI usage, reports, and settings. Any visual reference supplied during design is inspiration only; the product shall not reuse its brand, content, customer data, charts, labels, icons, or copied layout.

**Acceptance criteria:** Core screens have loading, empty, success, error, pending, offline, denied, and retry states; all demo content is generated; billing clearly distinguishes test/simulated payments from real payments; the design works on Android, iOS, and responsive web sizes.

### Online seller conversation-to-delivery workflow — Required

The product-owner-defined workflow covers automatic product replies, bank instructions, payment-slip collection, owner review notifications, approval-triggered order confirmation, Confirmed orders, Gave to delivery company, Delivered and Not delivered sections, tracking messages, delivery follow-ups, review requests, and customer-requested back-in-stock notifications. See [Customer order automation](customer-order-automation.md) for transitions, timing assumptions, acceptance requirements, and the implementation boundary. This workflow is required for the intended online-seller experience even where earlier release labels defer courier/review features; manual tracking entry does not depend on a live courier adapter.

### Owner onboarding, business learning, and language clarification — Required

Owners must be able to teach the assistant through an in-app chat. It asks useful follow-up questions, requests 2–3 anonymized examples of replies the owner has sent, and proposes persistent business knowledge and reply-style memories (friendly/professional tone, vocabulary, emojis, forms of address, and language mixing). Owners review important proposed memories before they become active. First use asks for English or Sinhala as the interface language, which can also be changed in Settings. Customer language remains separate from interface language.

WhatsApp/Messenger onboarding should start with a small number of clear actions: choose a channel, authorize the business number/Page through Meta, and verify the connection. Explain each step without asking owners for developer credentials. Provider-required verification can add steps.

**Provider decision updated 2026-11-04:** The owner authorized Gemini for learning and customer reply generation; this supersedes earlier AI-provider deferral for these features. Payment integration remains deferred. See [current implementation and verification boundaries](business-setup-implementation.md); native mobile UI, live Meta onboarding/delivery, and remaining order automation must not be treated as completed.

## 6. Non-functional requirements

### NFR-001 Availability and recovery — Required

Initial targets: 99.9% monthly API availability, critical-write RPO <= 5 minutes, regional recovery RTO <= 60 minutes, and webhook acceptance p95 <= 2 seconds after durable storage.

The system shall use multi-instance deployment, failure-zone distribution, health checks, graceful shutdown, connection draining, rolling/canary releases, backups, point-in-time recovery, and tested restore procedures.

### NFR-002 Performance and scale — Required

Initial target: normal API p95 <= 500 ms and p99 <= 2 seconds excluding asynchronous jobs and large uploads. The system shall apply quotas, rate limits, fair queues, bulkheads, bounded payloads, pagination, and protection against noisy tenants.

Load tests shall cover normal traffic, peak traffic, webhook bursts, media uploads, image jobs, queue backlog, database failover, and provider slowness.

### NFR-003 Security — Required / Release gate

Use least privilege, secure defaults, input validation, parameterized queries, output encoding, CSRF protection where applicable, secure headers, encryption in transit/at rest, managed secrets, token rotation, MFA for privileged users, dependency patching, secure mobile storage, and platform-compliant API permissions.

### NFR-004 Privacy — Required before public launch

Collect minimum necessary data; document purpose, retention, processor/provider, region, access, export, deletion, and legal basis where applicable. Redact PII from logs and traces. Review WhatsApp/Messenger platform policies and applicable privacy/payment regulations before launch.

### NFR-009 Billing safety and financial correctness — Required before paid launch

The billing subsystem shall use a provider-hosted/tokenized payment flow, integer minor units plus currency, immutable invoice line-item snapshots, idempotency keys, signed provider callbacks, a tenant billing ledger, reconciliation jobs, audit events, and a clear distinction between estimated, finalized, authorized, captured, failed, refunded, credited, disputed, and unknown states. Billing calculations must be deterministic and reproducible from metered usage records.

### NFR-005 Maintainability and portability — Required

Use modular boundaries, clear domain ownership, migrations, API versioning, ADRs, infrastructure as code, provider adapters, contract tests, operational runbooks, portable exports, documented recovery, and an upgrade calendar. Avoid provider-specific types leaking through the domain model.

### NFR-006 Observability — Required

Provide metrics, traces, structured logs, dashboards, alerts, correlation IDs, queue age/depth, database health, provider health, token expiry, reconciliation mismatches, backup freshness, cost/usage, and tenant-level quota visibility. Never log secrets, raw tokens, full payment data, or unnecessary message content.

### NFR-007 Mobile quality — Required

The Android and iOS apps shall handle network loss, retries, expired sessions, slow providers, queued actions, background limitations, accessibility basics, secure local storage, safe deep links, app updates, and clear pending/error states.

### NFR-008 Localization and configuration — Proposed

Support tenant time zone, currency, locale, date/number formatting, configurable templates, and future Sinhala/English localization without hard-coding user-visible text.

## 7. Reliability and failure behavior

| Failure | Required behavior |
|---|---|
| WhatsApp/Messenger unavailable | Queue sends, show pending/provider issue, retry with backoff, allow operator review |
| Provider webhook delayed/lost | Durable inbox plus scheduled reconciliation |
| Payment provider unclear | Set `unknown`/`needs_review`; do not mark paid or refunded without evidence |
| Courier unavailable | Preserve last-known status and timestamp; retry later |
| Image service unavailable | Allow manual matching and continue order workflow |
| Queue backlog | Apply priority queues, tenant fairness, back-pressure, alerts, and operator controls |
| Cache unavailable | Bypass cache safely with rate protection; database remains source of truth |
| Database failover | Retry safe operations, reject unsafe writes when necessary, expose status, recover with tested procedure |
| Malicious upload | Quarantine/reject, alert, preserve evidence according to policy |
| Secret compromise | Revoke/rotate, disable affected integration if necessary, investigate audit trail, communicate incident |

## 8. Data model baseline

Core entities: `Tenant`, `User`, `Membership`, `Role`, `Session`, `ProviderAccount`, `SecretReference`, `Customer`, `ChannelIdentity`, `Conversation`, `Message`, `Product`, `ProductVariant`, `MediaAsset`, `Cart`, `Order`, `OrderLine`, `Payment`, `Refund`, `Fulfillment`, `CourierEvent`, `Review`, `Subscription`, `Plan`, `Entitlement`, `PaymentMethodReference`, `BillingPeriod`, `UsageMeter`, `UsageRecord`, `UsageFinalization`, `Invoice`, `InvoiceLine`, `BillingLedgerEntry`, `AIProvider`, `AIModel`, `AIRequest`, `AIUsageRecord`, `AIResponse`, `PromptTemplate`, `AIApproval`, `AIUsageLimit`, `WebhookInbox`, `OutboxEvent`, `IdempotencyRecord`, `ReconciliationRun`, `AuditEvent`, `ExportRequest`, `DeletionRequest`, and `IncidentReference`.

Every tenant-owned entity must have a tenant scope or an explicit documented reason why it is platform-owned. Money uses integer minor units and ISO currency. Timestamps are stored in UTC with display time zone retained where business meaning requires it. External IDs are namespaced by provider and account.

Billing records must preserve the exact plan price, AI usage units, unit price, tax/discount/credit treatment, currency, billing-period boundaries, provider invoice/payment references, and calculation version used at charge time. Usage finalization is immutable; corrections are represented as credits or adjustments rather than rewriting historical usage.

## 9. API and integration requirements

- Version public APIs and define backward compatibility policy.
- Use idempotency keys for order creation, payment actions, refunds, outbound sends, exports, and other retriable writes.
- Use pagination, bounded filters, payload limits, request timeouts, correlation IDs, and consistent error codes.
- Define provider adapter interfaces for authorization, send, receive, status, media, and reconciliation.
- Pin provider API versions where possible and maintain a deprecation calendar.
- Test duplicate, delayed, out-of-order, invalid-signature, timeout, rate-limit, and provider-5xx scenarios.

## 9.1 Billing lifecycle example

Assume a tenant registers on 1 January and the monthly billing date is the first day of each month:

| Time | Required system behavior |
|---|---|
| Registration / plan activation | Collect business and user details, attach a provider-hosted card/payment method, accept billing terms, charge the one-time `LKR 2,500` registration fee, and create the subscription. |
| 1–31 January | Record each AI feature usage event with tenant, feature, units, unit price, provider/model, timestamp, and idempotency key. Show estimated January AI spend and alerts. |
| 31 January / period close | Stop accepting late usage for the closed period according to the policy, finalize January usage exactly once, create itemized AI usage line items, and make the final amount auditable. |
| 1 February | Create February invoice with two separately visible components: mandatory February base plan `LKR 2,000` plus finalized January AI usage. Charge the provider payment method once using an idempotency key. |
| Payment failure | Mark invoice/payment as failed or action-required, retry according to policy, notify tenant owner, apply grace-period entitlements, and never delete tenant data automatically. |
| Refund/credit/dispute | Create a linked adjustment, credit, refund, or dispute record. Do not rewrite the original invoice or usage history. |

The exact close time zone, tax/VAT handling, rounding rules, late-event policy, payment retry schedule, grace period, and currency remain configuration decisions and must be finalized before paid launch.

## 10. Security threat register

| ID | Risk | Likelihood / impact | Required mitigation | Status |
|---|---|---|---|---|
| SEC-01 | Cross-tenant data access | Medium / Critical | RLS, deny-by-default authorization, negative tests, external review | Open |
| SEC-02 | Stolen mobile session | Medium / High | Short-lived access, rotating refresh, revocation, MFA, secure OS storage | Open |
| SEC-03 | Provider token leak | Medium / Critical | Secret vault, redaction, least privilege, rotation drill | Open |
| SEC-04 | Forged/replayed webhook | Medium / High | Signature verification, inbox uniqueness, idempotency, replay tests | Open |
| SEC-05 | Malicious media/image input | Medium / High | Scanning, sandbox, limits, restricted network | Open |
| SEC-06 | Payment/order tampering | Medium / Critical | Server-side state machine, verified callbacks, reconciliation, dual review | Open |
| SEC-07 | Log/backup PII exposure | Medium / High | Redaction, encryption, access review, retention controls | Open |
| SEC-08 | Privileged insider misuse | Low/Medium / High | JIT access, MFA, approval, immutable audit, access review | Open |

## 11. Delivery risk register

| ID | Risk | Impact | Owner | Treatment | Status |
|---|---|---|---|---|---|
| REL-01 | Provider outage blocks messaging | High | Integrations | Queues, circuit breakers, status UI, manual fallback | Open |
| REL-02 | Database loss or operator error | Critical | Platform/SRE | PITR, immutable backups, restore drills, deletion protection | Open |
| REL-03 | Noisy tenant consumes capacity | High | SRE | Quotas, fair queues, bulkheads, per-tenant monitoring | Open |
| REL-04 | Dependency/API breaking change | High | Architecture | Adapters, contract tests, pinned versions, upgrade calendar | Open |
| REL-05 | Vendor lock-in | High | Architecture | Portable exports, IaC, replaceable interfaces, exit exercise | Open |
| REL-06 | Long-term maintenance neglected | High | Product/Engineering | Funded maintenance capacity, patch SLA, quarterly reviews | Open |
| REL-07 | Privacy or retention failure | Critical | Privacy/Product | Data inventory, retention jobs, legal-hold workflow, audits | Open |
| REL-08 | AI false match causes business error | High | AI/Product | Confidence thresholds, human approval, model/version audit | Open |

## 12. Build task backlog

Priority values: `P0` blocks safe foundation, `P1` required for MVP, `P2` required for commercial launch, `P3` later enhancement.

### Epic A — Product and governance

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| A-001 | Confirm target countries, currencies, languages, privacy obligations, and initial payment/courier providers | P0 | Product decision | Blocked — decision needed |
| A-002 | Convert this PRD into versioned ADRs and release scope | P0 | None | Ready |
| A-003 | Create data inventory, retention schedule, privacy policy inputs, and subprocessors list | P0 | A-001 | Ready |
| A-004 | Define on-call, incident severity, support, and customer communication policy | P0 | None | Ready |

### Epic B — Repository and platform foundation

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| B-001 | Create Spring Boot multi-module or modular package structure | P0 | A-002 | Ready |
| B-002 | Configure PostgreSQL, migrations, local development, test containers, and seed data | P0 | B-001 | Ready |
| B-003 | Configure CI with tests, SAST, dependency scan, secret scan, formatting, and artifact build | P0 | B-001 | In progress — PostgreSQL-backed Maven verify/artifact check, incremental Palantir Java formatting gate, CodeQL security-extended scan, full-history Gitleaks scan, Dependabot Maven/Actions updates, and pull-request dependency review configured; first successful remote CI run pending |
| B-004 | Define infrastructure as code, environments, configuration, and deployment strategy | P0 | A-004 | In progress — provider-neutral non-root OCI API image, readiness health check, immutable-image guidance, separate migration/API credentials, and rollout requirements documented; cloud/region-specific infrastructure and production media storage await the hosting decision |
| B-005 | Configure secret manager integration and redacted configuration handling | P0 | B-004 | Ready |
| B-006 | Add structured logs, correlation IDs, metrics, tracing, dashboards, and alert ownership | P1 | B-001 | In progress — request correlation IDs, secure response headers, and bounded custom Micrometer counters for HTTP errors, outbox, AI blocks, and billing events implemented; tracing/dashboards/alert ownership pending |

### Epic C — Identity and tenant isolation

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| C-001 | Implement users, memberships, roles, permissions, and tenant context | P0 | B-002 | In progress — persisted roles, authenticated authorities, owner/admin team-member provisioning, same-tenant role updates, and suspension/deactivation lifecycle implemented; invitation workflow pending |
| C-002 | Implement login, refresh-token rotation, logout, revocation, reset, and MFA hooks | P0 | C-001 | In progress — bearer-token logout, rotation, logout, and immediate revocation on member suspension/deactivation implemented; reset/MFA hooks pending |
| C-003 | Add tenant ID to tenant-owned schema and PostgreSQL RLS policies | P0 | C-001 | In progress — PostgreSQL RLS policies cover tenant_id tables including `app_users`; authenticated controller calls set transaction-local tenant context, and login/session lookup uses narrow user/email policies; production role/bootstrap verification pending |
| C-004 | Build authorization matrix and automated negative isolation tests | P0 | C-003 | In progress — role guards added to catalog/media, order, and audit APIs; PostgreSQL app-role RLS tests now cover cross-tenant reads/writes, awaiting CI execution and broader domain coverage |
| C-005 | Implement audit events for auth, admin, financial, export, and deletion actions | P0 | C-001 | In progress — tenant audit records cover successful login, known-account login failures (reason codes only), logout/session rotation, orders/payment-review, billing/subscription, messages, team-member and AI-control changes, customer/catalog updates, data-rights requests, and business-profile versioning; PostgreSQL rejects audit UPDATE/DELETE; CI-backed RLS coverage now includes the login-failure audit context; unknown-account event persistence and execution evidence from PostgreSQL CI pending |
| C-006 | Implement support access approval, time limits, and audit trail | P1 | C-005 | Ready |

### Epic D — Catalog and media

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| D-001 | Implement products, variants, SKU, prices, currency, availability, and versioned order snapshots | P1 | C-003 | In progress — generic product/variant SKU, price, availability, stock-aware validation, variant price/SKU order snapshots, inventory movement ledger, order reservation/release, and tenant-scoped balance visibility implemented; reconciliation and production stock operations pending |
| D-002 | Implement private media upload, validation, metadata, object storage, and signed URLs | P1 | B-005, C-003 | In progress — private local storage and authenticated download implemented; signed object-storage URLs pending |
| D-003 | Add malware scanning, quarantine, size/type limits, thumbnails, and lifecycle cleanup | P1 | D-002 | In progress — quarantine-first scan status lifecycle and download blocking implemented; external malware scanner, thumbnails, and lifecycle cleanup pending |
| D-004 | Add catalog and media tenant-isolation tests | P1 | D-001, D-003 | In progress — storage validation tests added; cross-tenant integration coverage pending |

### Epic E — Customers and conversations

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| E-001 | Implement customers, channel identities, preferences, tags, notes, and assignment | P1 | C-003 | In progress — tenant-scoped customer profile create/edit, channel identities, notes, tags, same-tenant assignment, generic communication preferences, and field-name-only audit records for profile changes implemented; live consent enforcement pending |
| E-002 | Implement conversations, messages, attachments, labels, internal notes, and status | P1 | E-001, D-002 | In progress — generic message history, attachment metadata, outbound delivery-state transitions, external-message idempotency, tenant-configurable labels, audited internal notes, and basic open/closed/snoozed status implemented; provider adapters pending |
| E-003 | Implement idempotency records, pagination, search, and conversation audit history | P1 | E-002 | In progress — message/webhook idempotency, tenant-scoped capped search, customer/product/conversation pagination, and conversation search across channel/status/labels/message text implemented; deeper audit views pending |

### Epic F — Orders and payment review

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| F-001 | Implement cart/order state machine and server-side total calculation | P1 | D-001, E-001 | In progress — draft orders, immutable price/name snapshots, currency checks, overflow-safe totals, and payment-review transition implemented |
| F-002 | Implement transactional outbox and order domain events | P0 | B-002, F-001 | In progress — order creation writes a durable pending outbox event in the same transaction; claim, processing, retry backoff, and dead-letter state transitions implemented |
| F-003 | Implement payment references, verified callbacks, review queue, approval/rejection, and refund workflow | P1 | F-001, B-005 | In progress — mock payment-review approve/reject/refund state machine, non-sensitive payment references/evidence notes, and audit/outbox events implemented; provider references/callbacks pending |
| F-004 | Implement payment/order reconciliation and mismatch handling | P1 | F-003 | Ready |
| F-005 | Add duplicate-submit, retry, and state-transition tests | P0 | F-001, F-003 | In progress — order state-transition and duplicate submission tests added; full integration retry coverage pending |

### Epic G — WhatsApp and Messenger integrations

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| G-001 | Confirm official product permissions, app review, account setup, and provider compliance | P0 | A-001 | Blocked — provider decisions |
| G-002 | Implement provider account connection and encrypted token references | P1 | B-005, C-003 | In progress — provider-neutral account records, secret-manager references, credential rotation, connection status, audit events, and live activation false implemented; real OAuth/token adapters pending |
| G-003 | Implement verified webhook ingress and durable inbox | P0 | G-002, F-002 | In progress — tenant-scoped test inbox, duplicate protection, HMAC-SHA256 verifier, and durable processing/retry/dead-letter lifecycle implemented; live provider ingress pending |
| G-004 | Implement async inbound/outbound message workers, retries, DLQ, and replay | P1 | G-003, E-002 | Ready |
| G-005 | Implement delivery/read status and provider reconciliation | P1 | G-004 | Ready |
| G-006 | Add provider contract tests, outage simulation, rate-limit handling, and kill switch | P0 | G-004 | Ready |

### Epic H — Queue and reliability platform

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| H-001 | Choose broker/queue technology and define priority, retry, visibility, and DLQ policies | P0 | A-002 | Ready |
| H-002 | Implement outbox publisher and consumer inbox/idempotency pattern | P0 | F-002, H-001 | In progress — durable outbox lifecycle, opt-in tenant-RLS-scoped scheduled worker with rotating tenant start, acknowledgement-failure lease recovery, and tenant/event unique transactional consumer inbox implemented; external broker adapter pending, PostgreSQL duplicate-concurrency tests added to CI but not yet executed |
| H-003 | Implement back-pressure, tenant fairness, bulkheads, and queue dashboards | P1 | H-002 | Ready |
| H-004 | Implement scheduled provider/order/payment/subscription reconciliation framework | P1 | H-002 | Ready |

### Epic I — AI image matching

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| I-001 | Define image matching use cases, confidence thresholds, human-review policy, and success metrics | P1 | A-002 | Ready |
| I-002 | Build isolated Python service API with tenant-scoped media references | P2 | I-001, D-002 | Deferred — Release 3 |
| I-003 | Add scanning, resource limits, model/version metadata, candidate results, and manual override | P2 | I-002 | Deferred — Release 3 |
| I-004 | Add unavailable/timeout behavior so order workflows continue manually | P2 | I-002 | Deferred — Release 3 |
| I-005 | Build Explain My Business setup for business profile, languages, tone, links, policies, and escalation rules | P1 | C-003 | In progress — generic business profile save, version history, published snapshots, and rollback implemented; richer structured knowledge fields pending |
| I-006 | Build product facts, versioned size charts, measurement guidance, delivery rules, and current-price retrieval | P1 | D-001, D-004 | In progress — tenant-scoped global/product-linked facts, English-language fallback, capped retrieval, current catalog price, variant prices, availability, and tracked stock context implemented; versioned size charts and product-linked media retrieval pending |
| I-007 | Build multilingual intent/reply preview with source facts, confidence, cost estimate, edit, test, publish, rollback, and archive | P1 | I-005, I-006 | In progress — test-mode multilingual preview returns tenant-scoped facts plus live product/variant context and business-profile version rollback is implemented; provider-backed generation and full publish UI pending |
| I-008 | Add AI approval policy for size uncertainty, stale data, complaints, payment/refunds, and order-changing actions | P0 | I-007, F-001 | Ready |
| I-009 | Add tenant-scoped knowledge retrieval, prompt-injection defenses, knowledge-version audit, and usage/cost records | P0 | I-007, FR-010B | In progress — tenant-scoped mock usage records, model, units, cost, and knowledge-version references implemented; retrieval and prompt-injection defenses pending |

### Epic J — Fulfillment, reviews, subscriptions

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| J-001 | Confirm OnePay Essential for Sri Lankan billing; verify Card-on-File/MIT recurring and variable-charge enablement, limits, onboarding, settlement, tokenization fees, and contract requirements; define courier provider separately | P0 | A-001 | Deferred — start only after explicit approval |
| J-002 | Implement fulfillment/tracking adapter, last-known status, retries, and reconciliation | P2 | J-001, H-004 | Deferred — Release 3 |
| J-003 | Implement reviews, reporting, moderation states, and audit | P2 | E-001 | Deferred — Release 3 |
| J-004 | Define Orbisly Starter registration fee `LKR 2,500`, mandatory monthly base price `LKR 2,000`, entitlements, limits, grace period, and billing-period boundaries | P1 | A-001 | Ready |
| J-005 | Implement subscription event inbox, entitlements, reconciliation, and billing admin | P1 | J-004, H-004 | In progress — mock Starter activation/cancellation, tenant-scoped entitlement response, registration-payment gate, and audit events implemented; provider subscription events/reconciliation pending |
| J-006 | Implement provider-hosted card setup and store only payment-method references | P1 | J-004, B-005 | Deferred — use mock payment method in testing |
| J-007 | Implement monthly base-plan invoice and first-charge idempotency | P1 | J-006 | In progress — mock monthly base invoice, billing period idempotency, and Starter subscription state implemented; provider charge flow deferred |
| J-008 | Implement AI usage metering, estimated spend, configurable limits, alerts, and kill switch | P1 | J-004, H-002 | In progress — mock preview usage metering, tenant usage listing/period summary, admin-configurable monthly unit limits, concurrency-safe enforcement, and kill switch implemented; spend alerts and provider-cost finalization pending |
| J-009 | Implement month-end usage finalization and immutable usage invoice line items | P1 | J-008 | In progress — tenant/period idempotent immutable usage finalization and separate base/AI invoice line records implemented with mock zero cost; provider-cost finalization pending |
| J-010 | Implement next-cycle invoice containing next base-plan charge plus previous-period AI usage | P1 | J-007, J-009 | Ready |
| J-011 | Implement payment retries, grace period, dunning, failed-payment UX, credits, refunds, and dispute status | P1 | J-005, J-010 | Ready — simulated payment only |
| J-012 | Add billing ledger reconciliation, duplicate-charge tests, provider webhook replay tests, and invoice calculation tests | P0 | J-005, J-010 | Ready — mock provider first |
| J-013 | Build a deterministic mock payment provider with fake cards, simulated callbacks, test invoices, failure/retry/refund flows, and a feature flag that prevents live charges | P0 | J-005, J-010 | In progress — mock invoice listing, idempotent monthly LKR 2,000 platform invoice, simulated paid/failed/refunded state validation, tenant-scoped idempotent billing event inbox, and live-charge guard implemented; full retry ledger pending |

### Epic K — Mobile applications

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| K-001 | Choose Android/iOS implementation approach and design system | P0 | A-002 | Blocked — technical decision |
| K-002 | Implement secure onboarding, login, tenant switcher, MFA, and session management | P1 | C-002 | Ready after K-001 |
| K-003 | Implement dashboard, inbox, customer, catalog, order, payment review, and settings screens | P1 | E-002, F-003 | Ready after K-001 |
| K-004 | Handle offline/slow network, retries, pending states, deep links, push notifications, and secure local storage | P1 | K-002 | Ready after K-001 |
| K-005 | Add accessibility, localization framework, crash reporting, performance monitoring, and release pipeline | P2 | K-002 | Deferred |

### Epic M — Web client

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| M-001 | Choose web application stack, browser support matrix, design system, and deployment model | P0 | A-002 | In progress — same-origin responsive HTML/CSS/ES modules served by Spring Boot, no third-party runtime packages; browser support matrix and production web deployment pending |
| M-002 | Implement web authentication, MFA, tenant switcher, session handling, and route protection | P1 | C-002 | In progress — workspace registration/sign-in, generic credential failures, in-memory bearer token, single-flight session rotation with sign-out race protection, and API 401 recovery implemented; MFA, tenant switching, and browser end-to-end tests pending |
| M-003 | Implement responsive dashboard, inbox, customers, catalog, orders, payment review, billing, and settings | P1 | E-002, F-003, FR-020 | In progress — responsive tenant overview, paginated conversation/customer/catalog/order views, customer/product create and edit flows with tenant-scoped updates and field-name-only audit records, draft-order creation, conversation history with explicitly unsent reply records, and manual payment-review actions implemented; settings and browser end-to-end coverage pending |
| M-004 | Implement secure browser payment-method setup using provider-hosted/tokenized checkout | P1 | J-006 | Ready |
| M-005 | Add CSRF/CSP/clickjacking protections, secure cookie/token policy, upload controls, and browser security headers | P0 | M-001 | In progress — restrictive same-origin CSP, frame denial, no-referrer policy, in-memory-only bearer token, same-origin API path enforcement, mutation role guards, and simulated-payment boundary implemented; upload controls and browser security review pending |
| M-006 | Add web accessibility, responsive tests, browser compatibility, deep links, error/pending states, and end-to-end tests | P1 | M-003 | In progress — responsive layouts, keyboard focus, semantic labels, loading/empty/permission/network states, and API-client unit tests implemented; browser matrix and end-to-end coverage pending |

### Epic L — Production readiness

| Task | Description | Priority | Depends on | Status |
|---|---|---:|---|---|
| L-001 | Configure multi-zone deployment, health checks, rolling/canary release, and rollback | P0 | B-004, B-006 | Ready |
| L-002 | Configure PostgreSQL backups, PITR, encrypted immutable copy, and restore verification | P0 | B-004 | Ready |
| L-003 | Create disaster recovery environment/runbook and measure RPO/RTO | P0 | L-002 | Ready |
| L-004 | Add load, soak, failover, queue-backlog, provider-outage, and noisy-tenant tests | P1 | B-006, H-003 | Ready |
| L-005 | Conduct independent security review and penetration test | P1 | C-004, G-006 | Blocked until core features complete |
| L-006 | Implement data export/deletion/retention/legal-hold workflows | P1 | A-003, C-005 | In progress — tenant-scoped idempotent export/correction/deletion request tracking, status lifecycle, legal-hold blocking, and audit evidence implemented; actual export executor and retention jobs pending |
| L-007 | Run production game day and approve launch checklist | P0 | L-001 through L-006 | Blocked until gates complete |

## 13. Requirement status summary

| Area | Required | Proposed/Deferred | Blocked decisions | Done |
|---|---:|---:|---:|---:|
| Identity, tenant, authorization | 7 | 0 | 0 | 0 |
| Catalog, media, customers | 5 | 1 | 0 | 0 |
| Social integrations | 4 | 0 | 2 | 0 |
| Orders, payments, fulfillment | 7 | 1 | 1 | 0 |
| AI, reviews, subscriptions | 3 | 3 | 1 | 0 |
| Reliability, privacy, SDLC | 8 | 1 | 0 | 0 |

## 14. Definition of Ready

A task is ready when its requirement, owner, dependencies, API/data impact, security/privacy impact, acceptance criteria, test approach, rollback or recovery behavior, and observability requirements are understood. Provider-dependent tasks also need the provider, account, permissions, API version, rate limits, and failure behavior defined.

## 15. Definition of Done

A task is done only when:

- Code and migrations are reviewed and merged through protected CI.
- Unit, integration, authorization, failure, and tenant-isolation tests pass.
- Logs, metrics, traces, audit events, and alerts exist for important paths.
- Secrets and PII handling are verified.
- Backward compatibility and rollback/recovery behavior are documented.
- Documentation/runbooks are updated.
- Acceptance criteria are demonstrated in a staging environment.
- No open Critical security issue or unowned High reliability issue remains.

## 16. Build sequence and first sprint

### First sprint goal

Create a safe foundation, not a feature-heavy demo.

1. Confirm A-001 decisions for launch country, currency, language, payment, courier, hosting region, and provider accounts.
2. Complete A-002, A-003, and A-004.
3. Complete B-001 through B-005.
4. Implement C-001 through C-004 with tenant-isolation tests.
5. Add a minimal health endpoint, structured audit event, migration, CI pipeline, and staging deployment.
6. Demonstrate that tenant A cannot access tenant B through an API test and that a database backup can be restored.

### First usable vertical slice

Tenant owner signs in, creates a product with private media, creates or imports a customer, creates a draft order, submits it for payment review, and sees every state transition in an audit trail. The slice works with no social provider connected and does not depend on AI.

## 17. Open decisions before implementation lock

These are intentionally marked as decisions, not silently guessed:

- Initial countries, currencies, tax model, and data residency.
- Initial payment provider: OnePay Essential is the primary lower-cost candidate for fully automatic subscription plus variable AI-usage billing; final selection remains pending merchant onboarding, Card-on-File/MIT enablement, live API verification, limits, tokenization fees, and contract review. PayHere Premium remains a fallback comparison, not the current default.
- Android/iOS technology choice and minimum supported OS versions.
- Hosting cloud/region, PostgreSQL service, queue/broker, object storage, secret manager, and observability vendors.
- Initial subscription plans, limits, trial, grace period, and billing currency.
- Confirm Orbisly Starter registration fee `LKR 2,500` and mandatory monthly base amount `LKR 2,000`; confirm currency/tax treatment, discounts, trial policy, grace period, payment retry schedule, and that AI usage is charged in arrears on the next cycle as specified above.
- Supported languages and localization priority.
- Initial WhatsApp Business Platform and Messenger business-account ownership/onboarding model.
- Initial retention periods and legal/privacy requirements.
- First release boundary: whether image matching, courier tracking, reviews, and subscriptions ship in the first commercial release or Release 3.

## Final product promise

The CRM is build-ready when the team can show secure tenant isolation, verified provider integrations, idempotent and recoverable event processing, auditable financial state, tested backup restoration, controlled secrets, privacy workflows, observable failure modes, and an owned maintenance plan. It is not build-ready merely because screens exist or a happy-path demo works.
