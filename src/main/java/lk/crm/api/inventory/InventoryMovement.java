package lk.crm.api.inventory;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "inventory_movements")
public class InventoryMovement {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "product_id", nullable = false) private UUID productId;
    @Column(name = "variant_id") private UUID variantId;
    @Column(nullable = false) private int delta;
    @Column(nullable = false, length = 100) private String reason;
    @Column(name = "reference_id", length = 255) private String referenceId;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected InventoryMovement() { }
    public InventoryMovement(UUID tenantId, UUID productId, UUID variantId, int delta, String reason, String referenceId) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.productId = productId; this.variantId = variantId;
        this.delta = delta; this.reason = reason; this.referenceId = referenceId; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProductId() { return productId; }
    public UUID getVariantId() { return variantId; }
    public int getDelta() { return delta; }
    public String getReason() { return reason; }
    public String getReferenceId() { return referenceId; }
    public Instant getCreatedAt() { return createdAt; }
}
