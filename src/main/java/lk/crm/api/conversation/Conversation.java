package lk.crm.api.conversation;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "conversations")
public class Conversation {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "customer_id", nullable = false) private UUID customerId;
    @Column(nullable = false, length = 32) private String channel;
    @Column(nullable = false, length = 32) private String status;
    @Column(name = "last_message_at") private Instant lastMessageAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected Conversation() { }
    public Conversation(UUID tenantId, UUID customerId, String channel) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.customerId = customerId;
        this.channel = channel; this.status = "OPEN"; this.createdAt = Instant.now();
    }
    public void touch(Instant at) { this.lastMessageAt = at; }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getCustomerId() { return customerId; }
    public String getChannel() { return channel; }
    public String getStatus() { return status; }
    public Instant getLastMessageAt() { return lastMessageAt; }
    public Instant getCreatedAt() { return createdAt; }
}
