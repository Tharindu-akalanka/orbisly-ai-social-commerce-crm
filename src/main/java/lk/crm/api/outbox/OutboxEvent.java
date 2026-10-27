package lk.crm.api.outbox;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "event_type", nullable = false, length = 100) private String eventType;
    @Column(name = "aggregate_type", nullable = false, length = 100) private String aggregateType;
    @Column(name = "aggregate_id", nullable = false) private UUID aggregateId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb") private String payload;
    @Column(nullable = false, length = 32) private String status;
    @Column(nullable = false) private int attempts;
    @Column(name = "available_at", nullable = false) private Instant availableAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "published_at") private Instant publishedAt;
    @Column(name = "last_error") private String lastError;
    @Column(name = "locked_at") private Instant lockedAt;

    protected OutboxEvent() { }
    public OutboxEvent(UUID tenantId, String eventType, String aggregateType, UUID aggregateId, String payload) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.eventType = eventType;
        this.aggregateType = aggregateType; this.aggregateId = aggregateId; this.payload = payload;
        this.status = "PENDING"; this.attempts = 0; this.availableAt = Instant.now(); this.createdAt = this.availableAt;
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getEventType() { return eventType; }
    public String getAggregateType() { return aggregateType; }
    public UUID getAggregateId() { return aggregateId; }
    public String getPayload() { return payload; }
    public String getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public Instant getAvailableAt() { return availableAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public String getLastError() { return lastError; }
    public Instant getLockedAt() { return lockedAt; }

    public void claim() {
        if (!"PENDING".equals(status) && !"RETRY".equals(status) && !"PROCESSING".equals(status))
            throw new IllegalStateException("Outbox event is not ready");
        status = "PROCESSING"; lockedAt = Instant.now();
    }

    public void markPublished() {
        if (!"PROCESSING".equals(status)) throw new IllegalStateException("Outbox event is not processing");
        status = "PUBLISHED"; publishedAt = Instant.now(); lockedAt = null; lastError = null;
    }

    public void markFailure(String error, int maxAttempts) {
        if (!"PROCESSING".equals(status)) throw new IllegalStateException("Outbox event is not processing");
        attempts++;
        lastError = error == null || error.isBlank() ? "delivery failed" : error.substring(0, Math.min(1000, error.length()));
        lockedAt = null;
        if (attempts >= maxAttempts) { status = "DEAD_LETTER"; return; }
        long delaySeconds = Math.min(3600L, 1L << Math.min(12, attempts - 1));
        availableAt = Instant.now().plusSeconds(delaySeconds);
        status = "RETRY";
    }
}
