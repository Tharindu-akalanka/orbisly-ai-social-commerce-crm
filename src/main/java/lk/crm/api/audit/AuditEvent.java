package lk.crm.api.audit;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "audit_events")
public class AuditEvent {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "actor_id") private UUID actorId;
    @Column(nullable = false, length = 100) private String action;
    @Column(name = "entity_type", nullable = false, length = 100) private String entityType;
    @Column(name = "entity_id") private UUID entityId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb") private String metadata;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;

    protected AuditEvent() { }
    public AuditEvent(UUID tenantId, UUID actorId, String action, String entityType, UUID entityId, String metadata) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.actorId = actorId; this.action = action;
        this.entityType = entityType; this.entityId = entityId;
        this.metadata = metadata == null || metadata.isBlank() ? "{}" : metadata; this.occurredAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getActorId() { return actorId; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public UUID getEntityId() { return entityId; }
    public String getMetadata() { return metadata; }
    public Instant getOccurredAt() { return occurredAt; }
}
