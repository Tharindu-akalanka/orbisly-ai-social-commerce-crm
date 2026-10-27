package lk.crm.api.order;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "sales_orders")
public class Order {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "customer_id", nullable = false) private UUID customerId;
    @Column(nullable = false, length = 3) private String currency;
    @Column(name = "subtotal_minor", nullable = false) private long subtotalMinor;
    @Column(name = "total_minor", nullable = false) private long totalMinor;
    @Column(nullable = false, length = 32) private String status;
    @Column(name = "payment_status", nullable = false, length = 32) private String paymentStatus;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Column(name = "payment_reference", length = 255) private String paymentReference;
    @Column(name = "payment_evidence_note", length = 500) private String paymentEvidenceNote;

    protected Order() { }
    public Order(UUID tenantId, UUID customerId, String currency, long subtotalMinor) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.customerId = customerId;
        this.currency = currency; this.subtotalMinor = subtotalMinor; this.totalMinor = subtotalMinor;
        this.status = "DRAFT"; this.paymentStatus = "NOT_SUBMITTED";
        this.createdAt = Instant.now(); this.updatedAt = this.createdAt;
    }
    public void submitForPaymentReview() {
        if (!"DRAFT".equals(status)) throw new IllegalStateException("Only draft orders can be submitted");
        this.status = "PAYMENT_REVIEW"; this.paymentStatus = "PENDING_REVIEW"; this.updatedAt = Instant.now();
    }
    public void approvePayment() {
        if (!"PAYMENT_REVIEW".equals(status) || !"PENDING_REVIEW".equals(paymentStatus)) throw new IllegalStateException("Order is not awaiting payment review");
        this.status = "CONFIRMED"; this.paymentStatus = "PAID"; this.updatedAt = Instant.now();
    }
    public void rejectPayment() {
        if (!"PAYMENT_REVIEW".equals(status) || !"PENDING_REVIEW".equals(paymentStatus)) throw new IllegalStateException("Order is not awaiting payment review");
        this.status = "PAYMENT_REJECTED"; this.paymentStatus = "REJECTED"; this.updatedAt = Instant.now();
    }
    public void requestRefund() {
        if (!"CONFIRMED".equals(status) || !"PAID".equals(paymentStatus)) throw new IllegalStateException("Only paid orders can be refunded");
        this.paymentStatus = "REFUND_PENDING"; this.updatedAt = Instant.now();
    }
    public void recordPaymentEvidence(String reference, String note) {
        if (reference != null && reference.replaceAll("[^0-9]", "").length() >= 13)
            throw new IllegalArgumentException("Raw card data cannot be stored as a payment reference");
        this.paymentReference = reference == null || reference.isBlank() ? null : reference.trim();
        this.paymentEvidenceNote = note == null || note.isBlank() ? null : note.trim();
        this.updatedAt = Instant.now();
    }
    public void approveRefund() {
        if (!"CONFIRMED".equals(status) || !"REFUND_PENDING".equals(paymentStatus)) throw new IllegalStateException("Order is not awaiting refund review");
        this.status = "REFUNDED"; this.paymentStatus = "REFUNDED"; this.updatedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getCustomerId() { return customerId; }
    public String getCurrency() { return currency; }
    public long getSubtotalMinor() { return subtotalMinor; }
    public long getTotalMinor() { return totalMinor; }
    public String getStatus() { return status; }
    public String getPaymentStatus() { return paymentStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getPaymentReference() { return paymentReference; }
    public String getPaymentEvidenceNote() { return paymentEvidenceNote; }
}
