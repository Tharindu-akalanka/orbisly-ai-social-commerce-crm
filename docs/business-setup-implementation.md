# Business setup, Gemini, language, and order sections

Implementation update: 2026-11-04.

## Owner experience

The mobile business home uses descriptive task cards rather than Chat/Memories/Connect tabs. “Tell us about your business” opens a full-screen conversation with a compact bottom composer, separate from the main tab navigation. Saved business information explains how approved facts affect replies. Channel setup has a selectable WhatsApp/Messenger walkthrough with three numbered stages and an explicit live-connection availability notice. These screens support English and Sinhala.

Customers & reviews shows searchable customer contacts and feedback on delivered orders. Owners/admins can record feedback received from a customer, with an optional 1–5 rating. Each review is explicitly labeled “Recorded by your team”; it is not presented as a verified customer submission. One review per order is enforced. Live message ingestion and automatic review collection remain pending.

Review endpoints are `GET /api/v1/customer-reviews` (optional customer filter, pagination), `GET /api/v1/customer-reviews/eligible-orders` (optional customer filter), and owner/admin `POST /api/v1/customer-reviews` (`orderId`, optional `rating`, `comment`). Order/customer identity comes from the tenant-scoped delivered order. Migration V47 adds forced RLS and composite tenant/order/customer foreign keys.

- First browser visit asks for English or Sinhala. The preference persists on this browser and can be changed from the app header or Settings. The interface preference does not force the customer's reply language.
- Owners/admins land on Business setup after sign-in. Progress is derived from their actual business description, active catalog products, and approved global business facts. A saved channel record never counts as a live channel connection.
- Business details can be saved without entering JSON. Existing custom rules, supported customer languages, and enabled actions are preserved.
- The learning chat asks about the business and, with Gemini enabled, adapts follow-up questions to the conversation. It asks for 2–3 anonymized customer-reply examples to learn friendly/professional tone, wording, forms of address, emojis, sentence length, and Sinhala/English mixing.
- Chat history and proposed memories persist per business. Only owner-selected proposals become active business facts. REPLY_STYLE facts describe the reusable voice. Existing policies are not silently overwritten; outdated memories can be archived. Restarting a learning chat keeps approved memories.
- Customer reply generation reads current tenant profile, active facts in either language, reply style, and catalog/inventory context. A selected product includes its variants and available quantities. Without a selected product, the initial implementation provides at most ten catalog entries and clearly instructs the model that this is a subset. Large catalogs need product retrieval before automatic sales can be considered complete.
- Conversations offer Generate AI reply. Generated text remains a draft in this build. Live delivery requires the official channel connection and outbound worker; AI cannot approve payment or claim an order was created.

## Gemini configuration

The product owner authorized Gemini for business learning and customer reply generation on 2026-11-04. This supersedes the earlier mock-only AI development restriction for those features. Live payments remain disabled.

Keep the server's key in ignored `.env` or a deployment secret manager:

```dotenv
AI_PROVIDER=gemini
GEMINI_API_KEY=<server-only-key>
GEMINI_MODEL=gemini-2.5-flash
```

Use `scripts/start-local.ps1` to load the allowed `.env` names into the server process and run the app. Spring Boot itself does not automatically load `.env`; other launch methods must supply these environment variables. The key never belongs in browser/mobile configuration, JSON responses, prompts, URLs, or version control. Do not copy a real key into documentation. The supplied local key was checked using a minimal provider request; availability was verified against the account's model list.

The adapter uses Google's [generateContent REST API](https://ai.google.dev/api/generate-content), structured JSON output, fixed HTTPS provider origin, header authentication, bounded response size, a 25-second request timeout, and no automatic provider retry. The selected `gemini-2.5-flash` model disables thinking for predictable small replies. Other model settings must be verified before changing the model. Blocked, truncated, malformed, missing-usage, and failed provider responses fail visibly without publishing new memories. The provider request is stateless; provider data handling remains governed by the project's Google service terms.

`AI_PROVIDER=guided` uses clearly labeled preset learning questions and mock customer replies. Gemini mode with a missing key reports unavailability; it never silently pretends to be live.

Successful Gemini calls record provider token usage with `UNPRICED` status. A stored zero monetary amount is an unpriced placeholder, not a claim of free usage. SaaS billing remains simulated; provider-cost reconciliation, pricing, persistent reservations for ambiguous/time-out usage, and charge reconciliation remain pending. Existing tenant AI pause/kill-switch and unit-limit checks apply before generation. The learning session is locked and versioned to reject stale tabs and duplicate committed submissions. A provider call that succeeded before a database failure may still incur external cost; no exactly-once provider-billing claim is made.

## Channel setup boundary

Business setup shows separate WhatsApp/Messenger guides: sign in with Meta → choose the business number/Page and grant access → return and verify connection. Owners are never asked for developer keys, webhook URLs, or credential-reference strings. Meta-required verification may add steps.

**Not yet implemented:** Embedded Signup/Facebook Login launch, secure OAuth state/code exchange, secret-manager provisioning, provider asset verification, webhook subscription, health test, live inbound/outbound adapters, and reconnection. The current build explicitly shows Not connected and explains that Orbisly's platform setup is pending. It does not provide a non-working Connect button or mark metadata as connected. The existing developer metadata API is not the owner onboarding interface.

Relevant primary reference: [Meta Embedded Signup](https://www.postman.com/meta/whatsapp-business-platform/documentation/du6gzjv/embedded-signup).

## Orders and fulfillment

Web Orders has adjacent Confirmed orders, Handover to delivery company, Delivered, and Not delivered sections, plus Payment review, Draft orders, and All orders. Click an order to see products, amount, status, and timeline. An owner/admin enters courier name and tracking number for a confirmed paid order; saving moves it to Handover to delivery company.

Only an explicit customer response, currently recorded by an owner/admin, moves it to Delivered or Not delivered. A late receipt can resolve Not delivered into Delivered. Silence never changes delivery status. The live inbound message-to-order confirmation handler remains pending.

Section filtering uses the relevant event timestamp (confirmation/handover/receipt/non-delivery report), while All orders uses creation time. The browser sends local-midnight start and exclusive next-day end instants, including the selected final day. Historical confirmation times remain unknown and are excluded when confirmation-date filtering is applied. No historical timestamps are fabricated.

Dispatch schedules a follow-up five calendar days after handoff and queues a durable dispatch notification request containing tracking and a 3–5 working-day estimate. Delivery/non-delivery clears the pending follow-up. Duplicate identical dispatch and receipt actions do not create new events. Payment review and fulfillment mutations lock the tenant-scoped order row.

`DELIVERY_FOLLOW_UP_ENABLED=true` enables the tenant-scoped polling worker that queues one follow-up intent per due order using row locks and SKIP LOCKED. It is off by default. A queued event is not a delivered message. A future provider sender must recheck current order state before sending a delayed intent and apply channel sending rules. Dispatch/review/follow-up message delivery and owner push notifications are still pending.

New endpoints:

- `GET /api/v1/business-setup`
- `GET /api/v1/business-learning`
- `POST /api/v1/business-learning/messages` (`version`, `message`, `language`)
- `POST /api/v1/business-learning/memories` (`version`, selected `indexes`)
- `POST /api/v1/business-learning/discard` and `/reset` (`version`)
- `GET /api/v1/orders/sections` (`status`, `from`, `to`, `page`, `size`)
- `GET /api/v1/orders/{id}`
- `POST /api/v1/orders/{id}/dispatch` (`trackingNumber`, `courierName`)
- `POST /api/v1/orders/{id}/delivery-confirmation` (`received`)

Migrations V45 and V46 add RLS-protected learning sessions and fulfillment timestamps. API role checks restrict business learning and fulfillment mutations to owner/admin.

## Verification evidence

- PostgreSQL 16 migrations through V47 and all 96 Java tests passed against an isolated local database, with no skipped tests. These include review validation, authorization, duplicate prevention, and real database tenant/foreign-key isolation. The application JAR was packaged successfully after stopping the test server to release Windows' file lock.
- All 12 web API/date/language tests passed. Real Chrome browser flows passed for Sinhala onboarding, approved memories, real Gemini learning/customer generation, tracking, date filtering, receipt confirmation, language persistence, cross-tenant isolation, and role denials.
- The Expo application passed TypeScript checks, lint with no errors (one pre-existing hook-dependency warning in the unmounted legacy ChatScreen), and Android/iOS/web JavaScript exports. A 390×844 Chrome run of the actual Expo web preview passed learning, memory approval, order handover/receipt/date filtering, product price/base-stock editing, and settings-language changes.
- These browser checks use fake test records and real, small Gemini calls. They do not demonstrate physical Android/iOS behavior or live WhatsApp/Messenger delivery. Opt-in reproducible scripts are under `tests/e2e/`.
- An additional 358×677 Chrome check passed the clarified business home, compact conversation composer, reduced keyboard viewport, saved information, channel walkthrough, customer review recording, duplicate prevention, tenant/role restrictions, and Sinhala. This check used learning response fixtures and made zero Gemini requests; see `tests/e2e/business-clarity-flow.cjs`.
- The npm installation reported dependency advisories. A follow-up audit request failed because the npm registry hostname could not be resolved; dependency advisory triage remains a release gate rather than a verified pass.

## Remaining scope

The mobile-first Expo Router app now has bilingual language selection, login/registration, learning chat, memory review/archive, channel setup explanations, conversation inbox/drafts, order sections/details/tracking, date filtering, product price/availability editing, base-stock adjustments, and language settings. Native calendars are used on Android/iOS; the web preview uses date fields. Physical Android/iOS installation, keyboard/calendar checks, signing and release remain pending.

Complete translation of older web dynamic/error/status copy; cross-device user language preferences; variant stock editing and adjustment idempotency; stock waitlists/restock messages; slip attachment ingestion and owner notifications; live Meta connections and customer messaging; payment evidence resubmission; full automation policy enforcement; courier/review adapters; production hardening and deployment remain pending.

The public password-reset request no longer issues or returns raw tokens. It reports temporary unavailability until a real reset-delivery path exists. The reset-token service remains available for a future delivery adapter.
