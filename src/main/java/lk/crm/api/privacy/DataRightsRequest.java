package lk.crm.api.privacy;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "data_rights_requests", uniqueConstraints = @UniqueConstraint(name = "uq_data_rights_request_key", columnNames = {"tenant_id", "idempotency_key"}))
public class DataRightsRequest {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "request_type", nullable = false, length = 32) private String requestType;
    @Column(name = "idempotency_key", nullable = false, length = 128) private String idempotencyKey;
    @Column(columnDefinition = "text") private String reason;
    @Column(nullable = false, length = 32) private String status;
    @Column(name = "legal_hold", nullable = false) private boolean legalHold;
    @Column(name = "requested_by") private UUID requestedBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "completed_at") private Instant completedAt;
    protected DataRightsRequest() { }
    public DataRightsRequest(UUID tenantId, String requestType, String idempotencyKey, String reason, UUID requestedBy) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.requestType = requestType; this.idempotencyKey = idempotencyKey;
        this.reason = reason; this.status = "REQUESTED"; this.requestedBy = requestedBy; this.createdAt = Instant.now();
    }
    public void updateStatus(String nextStatus) {
        if (!java.util.Set.of("REQUESTED", "IN_PROGRESS", "ON_HOLD", "COMPLETED", "REJECTED").contains(nextStatus)) throw new IllegalArgumentException("Unsupported data-rights status");
        if ("COMPLETED".equals(status) || "REJECTED".equals(status)) { if (!status.equals(nextStatus)) throw new IllegalStateException("Data-rights request is terminal"); return; }
        if (legalHold && "COMPLETED".equals(nextStatus)) throw new IllegalStateException("Legal hold blocks completion");
        if ("DELETION".equals(requestType) && "COMPLETED".equals(nextStatus)) throw new IllegalStateException("Deletion execution requires an approved retention and legal-hold workflow");
        status = nextStatus; if ("COMPLETED".equals(nextStatus) || "REJECTED".equals(nextStatus)) completedAt = Instant.now();
    }
    public void setLegalHold(boolean legalHold) { this.legalHold = legalHold; if (legalHold && "COMPLETED".equals(status)) status = "ON_HOLD"; }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getRequestType() { return requestType; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public boolean isLegalHold() { return legalHold; }
    public UUID getRequestedBy() { return requestedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
}
