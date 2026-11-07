# CRM UI/UX Requirements

## Design direction

Create an original, calm, professional CRM interface inspired only by the high-level idea of a mobile-first dashboard shown in the user reference. Do not copy the reference image, brand, layout, text, icons, illustrations, customer names, numbers, charts, or any other data from it. All content below is product-specific placeholder structure and must use generated/demo data only.

## Product experience

The same product language must work across Android, iOS, and responsive web. Mobile prioritizes quick actions and conversation/order handling. Web prioritizes operational dashboards, tables, filters, billing, catalog management, and reports.

**Owner clarification 2026-11-04:** Design mobile-first. Prioritize phone-sized chat, bottom navigation, one-handed actions, readable order cards, tracking entry, and date filters. Initial setup asks for English/Sinhala; Settings can change the interface language. The business-learning chat also asks for anonymized reply examples to learn the owner's friendly/professional tone and phrasing. Keep customer language, reply style, and interface language separate.

## Visual system

- Use an original CRM brand identity and logo created for this project.
- Use a neutral light base with one primary brand color, one accent color, semantic success/warning/error colors, and accessible contrast.
- Use a consistent spacing scale, 8-point layout grid, rounded but restrained surfaces, and clear hierarchy.
- Use a small custom icon set or a licensed icon library; do not copy icons from the reference.
- Use accessible typography, minimum touch targets, visible focus states, readable status labels, and color plus text for status communication.
- Use generated placeholders for charts and avatars. Never use the reference image’s data.
- Support light theme first and keep tokens ready for dark theme.

## Core screens

### Onboarding

1. Welcome and product value.
2. Business registration details.
3. User account details.
4. Workspace setup.
5. Payment step: test mode only during development; real OnePay connection is disabled until explicitly approved.
6. Channel connection setup for WhatsApp/Messenger.
7. Catalog/product setup.
8. Completion checklist with skip and resume.

### Authentication

- Sign in, sign up, forgot password, email/phone verification, MFA, reset password, session/device management, and logout.
- Show safe, understandable errors without revealing whether a sensitive account exists.

### Main application

- Overview dashboard: order status, conversation queue, customer activity, AI usage estimate, billing status, and system notices.
- Conversations: channel filters, search, assignment, unread state, language indicator, AI suggestion, human approval, and reply composer.
- Customers: profile, channel identities, preferences, notes, orders, conversations, and consent.
- Catalog: products, variants, prices, stock state, categories, media, and visibility.
- Orders: list, filters, timeline, payment review, fulfillment, exceptions, and audit trail.
- Billing: registration fee, monthly base fee, AI usage, estimates, invoices, payment status, test-mode indicator, and card-management placeholder.
- Reports: sales, order funnel, conversations, AI usage, provider health, and reconciliation.
- Settings: workspace, members/roles, channels, AI limits, notifications, retention, exports, and security.

## Online seller order workflow

Implement the shared web/mobile workflow specified in [Customer order automation](customer-order-automation.md). Orders have Awaiting payment, Payment review, Confirmed orders, Gave to delivery company, Delivered, and Not delivered sections with counts and an auditable timeline. Payment review opens the private slip, customer/order details, total, and authorized accept/reject actions. Owner notifications link directly to the order requiring review.

Confirmed orders offer a dispatch action with tracking number and courier details. Saving handoff moves the order to Gave to delivery company and shows the outbound tracking notification status. Show delivery estimate, handoff time, follow-up due time, customer receipt confirmation, non-delivery reports, and review-request state. No response remains pending confirmation; never show it as confirmed delivery.

Conversations show automatic replies and human handoffs clearly, including bank instructions, slip receipt, order confirmation, dispatch updates, delivery follow-ups, and back-in-stock messages. Provide owner controls to pause automation. Catalog/stock screens show pending back-in-stock requests and notification results for the corresponding product/variant.

## UI states

Every screen must define loading, empty, success, validation error, permission denied, network offline, provider unavailable, pending, and retry states. Billing and AI screens must clearly distinguish estimated, finalized, simulated, authorized, failed, refunded, and unknown states.

## AI conversation UI

- Show original customer language and detected language.
- Show AI suggestion separately from the final sent message.
- Show confidence and reason/source context where appropriate.
- Provide edit, regenerate, translate, approve, reject, and escalate actions.
- Never make a simulated AI reply look like a sent customer reply.

## Development constraints

- Use generated fixture data only in local/demo environments.
- Do not import, scrape, embed, or reuse data from the visual reference.
- Do not send real payment data during development.
- Keep all business rules in the backend; UI only renders authorized data and calls versioned APIs.
- Add responsive and accessibility tests for core flows.

## First UI slice

Build an original onboarding flow, sign-in flow, dashboard shell, conversation list/detail, customer profile, and test-mode billing screen. Use neutral generated names, amounts, charts, and avatars. Do not connect OnePay yet.
