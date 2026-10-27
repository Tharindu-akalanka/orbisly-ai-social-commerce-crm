# Business Knowledge and AI Agent Setup

## Problem this solves

Each business answers customers differently. A denim seller may repeatedly answer about product price, length, quality, size chart, measurements, delivery charges, catalog links, photos, and Sinhala/Tamil/English replies. A generic AI chatbot will give inconsistent or unsafe answers unless the business owner defines the facts, rules, and preferred response style.

## Product solution

Add an **Explain My Business** setup area. It is not unrestricted model training and does not send all business data into a permanent model. It creates a tenant-owned, versioned business knowledge base and response policy that the AI agent retrieves for each conversation.

The business owner can enter:

- Business name, description, location, operating hours, contact details, and supported languages.
- Products, variants, SKU, price, availability, fabric/quality notes, color, waist/length options, photos, catalog links, and social/page links.
- Size charts with units, waist/inseam/length measurements, fit notes, tolerance, and measurement instructions.
- Delivery areas, delivery fee by area/service, delivery time, pickup rules, payment methods, exchange/return policy, and unavailable-area policy.
- Common customer questions and approved answers.
- Reply tone, greeting, signature, emojis, language preference, maximum reply length, and whether to include links.
- Rules such as “never guess stock”, “do not promise a delivery date without a courier status”, “ask for waist and length before recommending a size”, and “send a human agent for complaints or payment disputes”.
- Escalation contacts and situations that always need human review.

## Example configuration: denim seller

This is only an example of how a tenant may configure the system. It is not a mandatory workflow, and the product must not assume that every business sells denim or follows these steps.

1. Owner creates a business profile and selects supported languages or automatic language detection.
2. Owner imports or enters products and attaches catalog/page links and product photos.
3. Owner adds a size chart and measurement instructions, including waist and length.
4. Owner sets price and delivery rules. The AI must use current catalog/price records, not old chat text.
5. Owner adds approved answers for quality, fabric, length, exchange, delivery, and order questions.
6. Owner uses **Test the agent** with sample customer messages in Sinhala, Tamil, English, and mixed language.
7. The preview shows the facts used, confidence, estimated AI cost, and the proposed reply.
8. Owner edits and publishes a knowledge version. Draft changes do not affect live replies until published.
9. The agent receives a catalog inquiry, detects language, identifies the product, asks for missing waist/length/quantity, recommends only from the approved size chart, and sends a reply for approval or low-risk auto-reply.
10. When the customer confirms an item, the agent collects the fields configured by that tenant and can create a draft order only if the tenant enables that action.

## Generic product and configuration principle

The CRM shall provide reusable primitives, not a fixed industry workflow. A business can create any product or service catalog with custom attributes, optional variants, price rules, media, links, availability, and customer-facing instructions. Size, waist, length, fabric, delivery area, or any other field is configurable metadata; none is required by the core platform.

Businesses may enable optional actions such as collecting a lead, creating a draft order, requesting approval, sending a catalog link, calculating a delivery charge, or escalating to a human. These actions are configured per tenant and per channel. The default behavior is answer-only and human-controlled; no industry-specific automation is silently enabled.

Pricing calculations must use the tenant’s configured catalog and pricing rules. The platform shall not infer a price from a social post or old conversation when a current catalog value is available. Custom fields and rules must be versioned, auditable, tenant-scoped, and safe to disable.

## Response policy

### Safe automatic replies

- Product availability and current price when the catalog record is current.
- Size-chart explanation and measurement instructions.
- Delivery fee and estimated delivery window when the configured rule applies.
- Approved quality/fabric/product details.
- Catalog, product, page, and measurement links.
- Order-information collection and draft-order confirmation.

### Human approval required

- Stock is missing, stale, or conflicting.
- Customer asks for a discount outside configured rules.
- Refunds, returns, exchanges, payment failures, complaints, threats, legal matters, or chargebacks.
- The AI is unsure of size, product identity, price, delivery fee, or language.
- The customer sends a photo that cannot be matched confidently.
- Any action that changes an order or sends a financial commitment.

## Knowledge architecture

- `BusinessProfile`: identity, tone, languages, hours, policies, escalation settings.
- `KnowledgeDocument`: owner-authored text or imported structured record with source and status.
- `ProductKnowledge`: product facts linked to catalog product/variant and current price/availability.
- `SizeChart`: versioned chart with measurement fields and guidance.
- `DeliveryRule`: area/service/fee/time rule with effective dates.
- `ResponseTemplate`: approved response by intent and language.
- `AgentRule`: allow/deny/escalate rule with priority and effective status.
- `KnowledgeVersion`: draft, review, published, archived, publisher, and timestamp.
- `AIRecommendation`: retrieved source IDs, detected language, intent, confidence, generated draft, model/version, and approval state.

## Data and safety rules

- Knowledge is tenant-scoped and cannot be retrieved across tenants.
- Every answer stores the knowledge version and source records used.
- Price, stock, delivery fee, and order state are read from current authoritative records; chat history is not authoritative for those facts.
- Unpublished or archived knowledge is never used for live replies.
- Uploaded documents and images are scanned and treated as untrusted input.
- Customer messages can contain prompt injection; external text cannot override business rules or system safety policy.
- The owner can preview, publish, roll back, export, and delete knowledge versions.
- AI replies are labeled as AI-assisted where required and remain auditable.

## First release acceptance criteria

- A non-technical business owner can configure business facts, product facts, size chart, delivery fees, languages, and approved answers without writing prompts.
- The agent answers the same price/size/delivery question consistently from the latest published data.
- The agent asks for missing waist/length instead of guessing a size.
- The agent can reply in Sinhala, Tamil, and English according to customer preference or detected language.
- A business owner can test, edit, publish, and roll back an agent configuration.
- Low-confidence, stale-data, payment, refund, complaint, and order-changing cases go to human review.
- Every generated reply records tenant, conversation, knowledge version, sources, language, confidence, usage, cost, and approval state.
