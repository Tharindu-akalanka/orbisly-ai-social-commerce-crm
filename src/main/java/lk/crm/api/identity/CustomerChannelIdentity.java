package lk.crm.api.identity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "customer_channel_identities", uniqueConstraints = @UniqueConstraint(
        name = "uq_customer_channel_identity", columnNames = {"tenant_id", "channel", "external_identity_id"}))
public class CustomerChannelIdentity {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "customer_id", nullable = false) private UUID customerId;
    @Column(nullable = false, length = 32) private String channel;
    @Column(name = "external_identity_id", nullable = false, length = 255) private String externalIdentityId;
    @Column(name = "display_name", length = 160) private String displayName;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected CustomerChannelIdentity() { }
    public CustomerChannelIdentity(UUID tenantId, UUID customerId, String channel, String externalIdentityId, String displayName) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.customerId = customerId; this.channel = channel;
        this.externalIdentityId = externalIdentityId; this.displayName = displayName; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getCustomerId() { return customerId; }
    public String getChannel() { return channel; }
    public String getExternalIdentityId() { return externalIdentityId; }
    public String getDisplayName() { return displayName; }
    public Instant getCreatedAt() { return createdAt; }
}
