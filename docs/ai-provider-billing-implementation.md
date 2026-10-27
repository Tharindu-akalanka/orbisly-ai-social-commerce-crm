# Multilingual AI and AI API Billing Implementation

## Business model

The CRM platform owner pays the AI provider’s API bill. Tenants do not receive the provider API key. The CRM meters each tenant’s AI usage and charges that tenant through the configured OnePay Card-on-File flow.

Customer invoice:

```text
Orbisly base subscription
+ AI conversation usage
+ AI translation/summarization usage
+ AI image-matching usage, if enabled
+ taxes/fees/credits
= amount charged through OnePay
```

## Request flow

```text
WhatsApp/Messenger webhook
  -> verified durable inbox
  -> conversation service
  -> AI policy/tenant-limit check
  -> AI provider adapter (server-side secret)
  -> structured language/intent/reply result
  -> human approval or low-risk auto-reply
  -> channel adapter
  -> immutable AI usage/cost record
  -> month-end finalization
  -> OnePay Card-on-File charge
```

## AI cost controls

- Per-request maximum cost and timeout.
- Per-tenant daily and monthly usage limits.
- Spend alerts at configurable percentages.
- Kill switch per tenant, feature, provider, and globally.
- Queue and concurrency limits so one tenant cannot exhaust the platform budget.
- No AI call when the tenant is disabled, over limit, payment-restricted, or lacks required consent/configuration.
- Manual fallback when the provider is slow, unavailable, unsafe, or returns low confidence.

## Required AI usage record

Store: tenant, conversation/message, feature, provider, model/version, request ID, input units, output units, cached units if applicable, currency, provider cost, tenant price, markup/pass-through policy version, status, latency, safety flags, approval state, and billing period. Do not store unnecessary raw prompts or responses in logs; apply retention and redaction policies.

## Multilingual behavior

1. Detect or use the customer’s preferred language.
2. Retrieve only tenant-authorized catalog, policy, order, and conversation context.
3. Generate a response in the customer’s language unless the agent chooses another language.
4. Preserve original text, detected language, translated text, draft response, and final sent response separately.
5. Require human review for payment, refunds, complaints, legal/safety topics, sensitive personal data, low confidence, and policy exceptions.

## Delivery tasks

- Define supported languages, tone, business policy sources, escalation rules, and auto-reply eligibility.
- Implement provider adapter interface with timeout, retry, circuit breaker, fallback, and model versioning.
- Add server-side secret storage and provider account health checks.
- Implement AI policy engine, tenant limits, spend alerts, per-request budget guard, and kill switches.
- Implement structured response schema and agent approval workflow.
- Implement AI usage ledger, cost calculation, reconciliation, month-end finalization, and OnePay invoice line item.
- Add tests for multilingual messages, prompt injection, tenant leakage, unsafe replies, duplicate webhooks, provider outage, budget exhaustion, and duplicate billing.
