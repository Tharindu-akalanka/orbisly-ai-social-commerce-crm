package lk.crm.api.order;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "sales_order_items")
public class OrderItem {
    @Id private UUID id;
    @Column(name = "order_id", nullable = false) private UUID orderId;
    @Column(name = "product_id", nullable = false) private UUID productId;
    @Column(name = "variant_id") private UUID variantId;
    @Column(name = "product_name", nullable = false, length = 180) private String productName;
    @Column(name = "variant_name", length = 180) private String variantName;
    @Column(length = 120) private String sku;
    @Column(name = "unit_price_minor", nullable = false) private long unitPriceMinor;
    @Column(nullable = false) private int quantity;
    @Column(name = "line_total_minor", nullable = false) private long lineTotalMinor;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "product_snapshot", nullable = false, columnDefinition = "jsonb") private String productSnapshot;

    protected OrderItem() { }
    public OrderItem(UUID orderId, UUID productId, UUID variantId, String productName, String variantName, String sku, long unitPriceMinor, int quantity,
                     long lineTotalMinor, String productSnapshot) {
        this.id = UUID.randomUUID(); this.orderId = orderId; this.productId = productId; this.variantId = variantId;
        this.productName = productName; this.variantName = variantName; this.sku = sku; this.unitPriceMinor = unitPriceMinor; this.quantity = quantity;
        this.lineTotalMinor = lineTotalMinor; this.productSnapshot = productSnapshot == null ? "{}" : productSnapshot;
    }
    public UUID getId() { return id; }
    public UUID getOrderId() { return orderId; }
    public UUID getProductId() { return productId; }
    public UUID getVariantId() { return variantId; }
    public String getProductName() { return productName; }
    public String getVariantName() { return variantName; }
    public String getSku() { return sku; }
    public long getUnitPriceMinor() { return unitPriceMinor; }
    public int getQuantity() { return quantity; }
    public long getLineTotalMinor() { return lineTotalMinor; }
}
