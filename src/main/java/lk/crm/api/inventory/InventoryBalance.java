package lk.crm.api.inventory;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "inventory_balances", uniqueConstraints = @UniqueConstraint(
        name = "uq_inventory_stock_key", columnNames = {"tenant_id", "stock_key"}))
public class InventoryBalance {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "product_id", nullable = false) private UUID productId;
    @Column(name = "variant_id") private UUID variantId;
    @Column(name = "stock_key", nullable = false, length = 300) private String stockKey;
    @Column(name = "on_hand", nullable = false) private int onHand;
    @Column(nullable = false) private int reserved;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected InventoryBalance() { }
    public InventoryBalance(UUID tenantId, UUID productId, UUID variantId, String stockKey) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.productId = productId; this.variantId = variantId;
        this.stockKey = stockKey; this.updatedAt = Instant.now();
    }
    public void adjust(int delta) {
        long next = (long) onHand + delta;
        if (next < reserved || next > Integer.MAX_VALUE) throw new IllegalArgumentException("Stock adjustment would create an invalid balance");
        onHand = (int) next; updatedAt = Instant.now();
    }
    public void reserve(int quantity) {
        if (quantity <= 0 || (long) reserved + quantity > onHand) throw new IllegalArgumentException("Insufficient available stock");
        reserved += quantity; updatedAt = Instant.now();
    }
    public void release(int quantity) {
        if (quantity < 0 || quantity > reserved) throw new IllegalArgumentException("Invalid stock release");
        reserved -= quantity; updatedAt = Instant.now();
    }
    public void consumeReserved(int quantity) {
        if (quantity < 0 || quantity > reserved) throw new IllegalArgumentException("Invalid stock consumption");
        onHand -= quantity; reserved -= quantity; updatedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProductId() { return productId; }
    public UUID getVariantId() { return variantId; }
    public String getStockKey() { return stockKey; }
    public int getOnHand() { return onHand; }
    public int getReserved() { return reserved; }
    public int getAvailable() { return onHand - reserved; }
    public Instant getUpdatedAt() { return updatedAt; }
}
