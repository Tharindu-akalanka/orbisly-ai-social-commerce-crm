package lk.crm.api.webhook;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "webhook_inbox", uniqueConstraints = @UniqueConstraint(
        name = "uq_webhook_event", columnNames = {"tenant_id", "channel", "external_event_id"}))
public class WebhookInboxEvent {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(nullable = false, length = 32) private String channel;
    @Column(name = "external_event_id", nullable = false, length = 255) private String externalEventId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb") private String payload;
    @Column(nullable = false, length = 32) private String status;
    @Column(nullable = false) private int attempts;
    @Column(name = "received_at", nullable = false) private Instant receivedAt;
    @Column(name = "processed_at") private Instant processedAt;

    protected WebhookInboxEvent() { }
    public WebhookInboxEvent(UUID tenantId, String channel, String externalEventId, String payload) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.channel = channel;
        this.externalEventId = externalEventId; this.payload = payload; this.status = "PENDING";
        this.attempts = 0; this.receivedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getChannel() { return channel; }
    public String getExternalEventId() { return externalEventId; }
    public String getPayload() { return payload; }
    public String getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public Instant getReceivedAt() { return receivedAt; }
    public Instant getProcessedAt() { return processedAt; }
}
