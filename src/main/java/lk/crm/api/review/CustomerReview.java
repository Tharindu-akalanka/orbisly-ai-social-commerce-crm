package lk.crm.api.review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customer_reviews")
public class CustomerReview {
    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    private Integer rating;

    @Column(nullable = false, length = 4000)
    private String comment;

    @Column(nullable = false, length = 32)
    private String source;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    protected CustomerReview() {}

    public CustomerReview(UUID tenantId, UUID customerId, UUID orderId, Integer rating, String comment) {
        if (rating != null && (rating < 1 || rating > 5))
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        if (comment == null || comment.isBlank() || comment.trim().length() > 4000)
            throw new IllegalArgumentException("Customer feedback is required");
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.customerId = customerId;
        this.orderId = orderId;
        this.rating = rating;
        this.comment = comment.trim();
        this.source = "OWNER_RECORDED";
        this.recordedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public Integer getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public String getSource() {
        return source;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
