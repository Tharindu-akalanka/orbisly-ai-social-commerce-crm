package lk.crm.api.channel;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "channel_connections", uniqueConstraints = @UniqueConstraint(
        name = "uq_channel_connection_account", columnNames = {"tenant_id", "provider", "external_account_id"}))
public class ChannelConnection {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(nullable = false, length = 32) private String provider;
    @Column(name = "external_account_id", nullable = false, length = 255) private String externalAccountId;
    @Column(name = "credential_reference", nullable = false, length = 255) private String credentialReference;
    @Column(nullable = false, length = 32) private String status;
    @Column(name = "live_enabled", nullable = false) private boolean liveEnabled;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected ChannelConnection() { }
    public ChannelConnection(UUID tenantId, String provider, String externalAccountId, String credentialReference) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.provider = provider;
        this.externalAccountId = externalAccountId; this.credentialReference = credentialReference;
        this.status = "DISCONNECTED"; this.liveEnabled = false; this.createdAt = Instant.now(); this.updatedAt = this.createdAt;
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getProvider() { return provider; }
    public String getExternalAccountId() { return externalAccountId; }
    public String getCredentialReference() { return credentialReference; }
    public String getStatus() { return status; }
    public boolean isLiveEnabled() { return liveEnabled; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void update(String credentialReference, String status) {
        if (credentialReference != null && !credentialReference.isBlank()) this.credentialReference = credentialReference.trim();
        if (status != null) {
            String normalized = status.toUpperCase(java.util.Locale.ROOT);
            if (!java.util.Set.of("CONNECTED", "DISCONNECTED", "ERROR").contains(normalized))
                throw new IllegalArgumentException("Unsupported channel connection status");
            this.status = normalized;
        }
        this.liveEnabled = false;
        this.updatedAt = Instant.now();
    }
}
