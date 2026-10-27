package lk.crm.api.catalog.variant;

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
@Table(name = "product_variants", uniqueConstraints = @UniqueConstraint(
        name = "uq_product_variant_tenant_sku", columnNames = {"tenant_id", "sku"}))
public class ProductVariant {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "product_id", nullable = false) private UUID productId;
    @Column(nullable = false, length = 180) private String name;
    @Column(nullable = false, length = 120) private String sku;
    @Column(name = "price_minor") private Long priceMinor;
    @Column(name = "availability_status", nullable = false, length = 32) private String availabilityStatus;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "custom_attributes", nullable = false, columnDefinition = "jsonb") private String customAttributes;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected ProductVariant() { }
    public ProductVariant(UUID tenantId, UUID productId, String name, String sku, Long priceMinor,
                          String availabilityStatus, String customAttributes) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.productId = productId; this.name = name;
        this.sku = sku; this.priceMinor = priceMinor; this.availabilityStatus = availabilityStatus;
        this.customAttributes = customAttributes == null || customAttributes.isBlank() ? "{}" : customAttributes;
        this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProductId() { return productId; }
    public String getName() { return name; }
    public String getSku() { return sku; }
    public Long getPriceMinor() { return priceMinor; }
    public String getAvailabilityStatus() { return availabilityStatus; }
    public String getCustomAttributes() { return customAttributes; }
    public Instant getCreatedAt() { return createdAt; }
}
