package lk.crm.api.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "catalog_products")
public class Product {
    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(name = "price_minor", nullable = false)
    private long priceMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(length = 120)
    private String sku;

    @Column(name = "availability_status", nullable = false, length = 32)
    private String availabilityStatus;

    @Column(name = "product_url", length = 1000)
    private String productUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_attributes", nullable = false, columnDefinition = "jsonb")
    private String customAttributes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Product() {}

    public Product(
            UUID tenantId,
            String name,
            String description,
            long priceMinor,
            String currency,
            String sku,
            String availabilityStatus,
            String productUrl,
            String customAttributes) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.name = name;
        this.description = description;
        this.priceMinor = priceMinor;
        this.currency = currency;
        this.status = "ACTIVE";
        this.sku = sku;
        this.availabilityStatus =
                availabilityStatus == null || availabilityStatus.isBlank() ? "IN_STOCK" : availabilityStatus;
        this.productUrl = productUrl;
        this.customAttributes = customAttributes == null || customAttributes.isBlank() ? "{}" : customAttributes;
        this.createdAt = Instant.now();
    }

    public void updateDetails(
            String name,
            String description,
            long priceMinor,
            String currency,
            String sku,
            String availabilityStatus,
            String productUrl,
            String customAttributes) {
        this.name = name;
        this.description = description;
        this.priceMinor = priceMinor;
        this.currency = currency;
        this.sku = sku;
        this.availabilityStatus = availabilityStatus;
        this.productUrl = productUrl;
        this.customAttributes = customAttributes == null || customAttributes.isBlank() ? "{}" : customAttributes;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public long getPriceMinor() {
        return priceMinor;
    }

    public String getCurrency() {
        return currency;
    }

    public String getStatus() {
        return status;
    }

    public String getSku() {
        return sku;
    }

    public String getAvailabilityStatus() {
        return availabilityStatus;
    }

    public String getProductUrl() {
        return productUrl;
    }

    public String getCustomAttributes() {
        return customAttributes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
