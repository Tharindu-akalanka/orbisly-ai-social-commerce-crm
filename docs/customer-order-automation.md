# Customer conversation, payment, delivery, and restock automation

Requirement status: Required; implementation and end-to-end verification pending.
Product-owner clarification recorded: 2026-11-04.

## Business setup and automatic sales conversations

Owners maintain products, variants, prices, stock, product descriptions/photos, bank-transfer instructions, delivery charges, and business policies in their own workspace. The assistant uses current, authorized business data to answer WhatsApp and Messenger inquiries automatically and collect the information needed for an order. It asks for clarification when the product, variant, quantity, or customer intent is ambiguous.

This is a configurable workflow for online sellers, independent of product category. A tenant enables the actions it needs. Routine replies do not require owner approval for every message; payment approval remains a human decision. Live provider connections remain a separate implementation and activation step.

## Bank transfer and payment review

1. Send the relevant product details and availability to the customer.
2. When the customer wants to order, collect the selected items, variants, quantities, recipient name, telephone number, and delivery address. Show the server-calculated order total including delivery charges and obtain customer agreement.
3. Send the business's approved bank-transfer details and request a payment slip. Keep the order awaiting payment; do not claim it is confirmed.
4. Link an incoming slip to the correct tenant, customer, conversation, and order. If there are multiple possible orders, clarify before attaching it. Store the slip as private payment evidence subject to upload validation and access controls.
5. Move the order into Payment review and notify the owner that a payment slip needs review. The notification opens the order and its evidence.
6. Only the owner or an authorized payment reviewer can accept or reject the payment. A slip, OCR result, or AI interpretation cannot approve payment.
7. On acceptance, move the order to Confirmed orders and queue an automatic order-confirmation message to the customer. Record the reviewer and review time.
8. On rejection, retain the evidence and reason, tell the customer payment could not be confirmed, and permit corrected evidence to be submitted for a new review.

## Dispatch and delivery sections

| App section | Entry condition | Automated action |
|---|---|---|
| Awaiting payment | Customer agreed to order; payment evidence not yet submitted | Send bank details and request slip |
| Payment review | Payment slip received and linked | Notify owner to review |
| Confirmed orders | Authorized reviewer accepts payment | Send order-confirmation message |
| Gave to delivery company | Owner records courier handoff and tracking number for a confirmed order | Send dispatch message with tracking number and estimated 3–5 working-day delivery |
| Delivered | Customer explicitly confirms receipt of the identified order | Request a product review after receipt |
| Not delivered | Customer explicitly says the identified dispatched order has not arrived | Notify owner and retain tracking details for investigation |

Entering the tracking number as part of the owner's dispatch action records the courier handoff timestamp and moves the order to Gave to delivery company. A later correction to the tracking number is audited and must not create a second dispatch or reset the original follow-up clock.

The dispatch message explains that the order has been handed to the delivery company, provides the tracking number, gives the estimated 3–5 working-day arrival period, and asks the customer to confirm receipt and review the product after checking it. The estimate is not a guaranteed delivery date. The owner can configure delivery wording and estimates for the business.

Five days after handoff, if the customer has not confirmed whether the order arrived, send one automatic follow-up asking whether it has arrived. Initial scheduling assumption: five calendar days after handoff; the 3–5 working-day delivery estimate is a separate setting. Keep both settings explicit and tenant-configurable. A customer response confirming receipt moves the order to Delivered; a response saying it has not arrived moves it to Not delivered. Silence alone never marks an order Delivered or Not delivered. Ambiguous responses and multiple outstanding orders require clarification. Later explicit receipt confirmation can resolve a Not delivered order into Delivered with an audit trail.

Only send follow-ups while the order is still awaiting delivery confirmation. Cancel pending follow-ups when the order is delivered, cancelled, refunded, or otherwise closed. Do not repeatedly chase customers by default. Show unanswered follow-ups to the owner as pending confirmation. Review requests are sent once for the identified order and do not change payment or delivery status.

## Back-in-stock messages

When a customer requests an unavailable product or variant, explain its current availability and offer to notify them when it returns. Record their request against the exact product/variant, customer, conversation, channel, and tenant. An affirmative notification request subscribes them; do not treat every product inquiry as consent.

When the owner updates stock or an inventory event makes that product/variant sellable again, notify subscribed customers automatically through their originating channel. For example: "The black, medium item you asked about is back in stock. Would you like to order it?" Use the current product name, variant, and availability. The message invites an order; it does not create one or promise reserved stock.

Recheck sellable availability before sending. Duplicate stock events do not send duplicate notifications. After a successful notification, mark that request fulfilled; another notification requires a new request. Customers can withdraw the request, and withdrawn requests receive no message. Track unsuccessful sends visibly and retry transient failures safely.

## Reliability and acceptance requirements

- Duplicate inbound messages, slips, owner approvals, stock events, dispatch actions, and worker retries must not create duplicate orders, notifications, confirmations, reservations, or follow-ups.
- Order transitions, notifications, and customer messages use durable events. A failed send does not undo an approved payment or falsely indicate that a message was delivered. Display queued, sent, failed, and unknown states accurately.
- Before delayed sends or delivery-status changes, recheck the current order state and the customer's latest response. Serialize competing updates so a delivery confirmation does not race with a stale follow-up.
- Enforce tenant and role permissions for evidence, bank instructions, order actions, stock updates, and scheduled jobs. Never expose one customer's slip or address to another customer.
- Customer messages use the connected provider's permitted sending mechanism; if a scheduled message cannot be sent, surface an actionable pending/failed status to the owner.
- Verify the complete inquiry → order agreement → bank instructions → slip → owner approval → confirmation → dispatch → customer receipt → review path, plus rejection/resubmission, no-response follow-up, non-delivery, late receipt, restock notifications, unavailable stock, duplicate/retry, and cross-tenant cases.

## Current implementation boundary

The existing order model includes draft, payment review, payment rejection, confirmation, and refund transitions with payment-reference/evidence-note fields. This document specifies the additional attachment ingestion, owner notifications, customer messaging, dispatch/tracking, delivery sections, follow-up scheduling, reviews, and back-in-stock subscriptions. It does not claim those features are implemented or verified.
