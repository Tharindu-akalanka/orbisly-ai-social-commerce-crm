package lk.crm.api.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sales_orders")
public class Order {
    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "subtotal_minor", nullable = false)
    private long subtotalMinor;

    @Column(name = "total_minor", nullable = false)
    private long totalMinor;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "payment_status", nullable = false, length = 32)
    private String paymentStatus;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "payment_reference", length = 255)
    private String paymentReference;

    @Column(name = "payment_evidence_note", length = 500)
    private String paymentEvidenceNote;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "tracking_number", length = 160)
    private String trackingNumber;

    @Column(name = "courier_name", length = 160)
    private String courierName;

    @Column(name = "handed_over_at")
    private Instant handedOverAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "not_delivered_at")
    private Instant notDeliveredAt;

    @Column(name = "delivery_follow_up_at")
    private Instant deliveryFollowUpAt;

    @Column(name = "delivery_follow_up_queued_at")
    private Instant deliveryFollowUpQueuedAt;

    protected Order() {}

    public Order(UUID tenantId, UUID customerId, String currency, long subtotalMinor) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.customerId = customerId;
        this.currency = currency;
        this.subtotalMinor = subtotalMinor;
        this.totalMinor = subtotalMinor;
        this.status = "DRAFT";
        this.paymentStatus = "NOT_SUBMITTED";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void submitForPaymentReview() {
        if (!"DRAFT".equals(status)) throw new IllegalStateException("Only draft orders can be submitted");
        this.status = "PAYMENT_REVIEW";
        this.paymentStatus = "PENDING_REVIEW";
        this.updatedAt = Instant.now();
    }

    public void approvePayment() {
        if (!"PAYMENT_REVIEW".equals(status) || !"PENDING_REVIEW".equals(paymentStatus))
            throw new IllegalStateException("Order is not awaiting payment review");
        this.status = "CONFIRMED";
        this.paymentStatus = "PAID";
        this.updatedAt = Instant.now();
        this.confirmedAt = this.updatedAt;
    }

    public void rejectPayment() {
        if (!"PAYMENT_REVIEW".equals(status) || !"PENDING_REVIEW".equals(paymentStatus))
            throw new IllegalStateException("Order is not awaiting payment review");
        this.status = "PAYMENT_REJECTED";
        this.paymentStatus = "REJECTED";
        this.updatedAt = Instant.now();
    }

    public void requestRefund() {
        if (!"CONFIRMED".equals(status) || !"PAID".equals(paymentStatus))
            throw new IllegalStateException("Only paid orders can be refunded");
        this.paymentStatus = "REFUND_PENDING";
        this.updatedAt = Instant.now();
    }

    public void recordPaymentEvidence(String reference, String note) {
        if (reference != null && reference.replaceAll("[^0-9]", "").length() >= 13)
            throw new IllegalArgumentException("Raw card data cannot be stored as a payment reference");
        this.paymentReference = reference == null || reference.isBlank() ? null : reference.trim();
        this.paymentEvidenceNote = note == null || note.isBlank() ? null : note.trim();
        this.updatedAt = Instant.now();
    }

    public void approveRefund() {
        if (!"CONFIRMED".equals(status) || !"REFUND_PENDING".equals(paymentStatus))
            throw new IllegalStateException("Order is not awaiting refund review");
        this.status = "REFUNDED";
        this.paymentStatus = "REFUNDED";
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public boolean dispatch(String trackingNumber, String courierName, Instant now) {
        String tracking = trackingNumber.trim();
        String courier = courierName.trim();
        if (tracking.isEmpty() || tracking.length() > 160 || courier.isEmpty() || courier.length() > 160)
            throw new IllegalArgumentException(
                    "Tracking number and delivery company are required (maximum 160 characters each)");
        if (handedOverAt != null && tracking.equals(this.trackingNumber) && courier.equals(this.courierName))
            return false;
        if (!"CONFIRMED".equals(status) || !"PAID".equals(paymentStatus))
            throw new IllegalStateException("Only a confirmed, paid order can be handed to a delivery company");
        this.trackingNumber = tracking;
        this.courierName = courier;
        this.handedOverAt = now;
        this.deliveryFollowUpAt = now.plus(5, java.time.temporal.ChronoUnit.DAYS);
        this.status = "HANDED_TO_DELIVERY";
        this.updatedAt = now;
        return true;
    }

    public boolean recordCustomerReceipt(boolean received, Instant now) {
        String target = received ? "DELIVERED" : "NOT_DELIVERED";
        if (target.equals(status)) return false;
        if (!"HANDED_TO_DELIVERY".equals(status) && !(received && "NOT_DELIVERED".equals(status)))
            throw new IllegalStateException("This order is not awaiting customer delivery confirmation");
        this.status = target;
        this.updatedAt = now;
        this.deliveryFollowUpAt = null;
        if (received) this.deliveredAt = now;
        else this.notDeliveredAt = now;
        return true;
    }

    public void markDeliveryFollowUpQueued(Instant now) {
        this.deliveryFollowUpQueuedAt = now;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public String getCourierName() {
        return courierName;
    }

    public Instant getHandedOverAt() {
        return handedOverAt;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public Instant getNotDeliveredAt() {
        return notDeliveredAt;
    }

    public Instant getDeliveryFollowUpAt() {
        return deliveryFollowUpAt;
    }

    public Instant getDeliveryFollowUpQueuedAt() {
        return deliveryFollowUpQueuedAt;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public String getCurrency() {
        return currency;
    }

    public long getSubtotalMinor() {
        return subtotalMinor;
    }

    public long getTotalMinor() {
        return totalMinor;
    }

    public String getStatus() {
        return status;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getPaymentReference() {
        return paymentReference;
    }

    public String getPaymentEvidenceNote() {
        return paymentEvidenceNote;
    }
}
