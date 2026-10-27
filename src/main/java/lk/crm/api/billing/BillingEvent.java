package lk.crm.api.billing;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "billing_event_inbox", uniqueConstraints = @UniqueConstraint(
        name = "uq_billing_event_provider_id", columnNames = {"tenant_id", "provider_event_id"}))
public class BillingEvent {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "invoice_id", nullable = false) private UUID invoiceId;
    @Column(name = "provider_event_id", nullable = false, length = 255) private String providerEventId;
    @Column(nullable = false, length = 32) private String status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected BillingEvent() { }
    public BillingEvent(UUID tenantId, UUID invoiceId, String providerEventId, String status) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.invoiceId = invoiceId;
        this.providerEventId = providerEventId; this.status = status; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getInvoiceId() { return invoiceId; }
    public String getProviderEventId() { return providerEventId; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
