package lk.crm.api.knowledge;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "business_knowledge_facts")
public class BusinessKnowledgeFact {
    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "product_id")
    private UUID productId;

    @Column(nullable = false, length = 64)
    private String category;

    @Column(name = "fact_key", nullable = false, length = 160)
    private String factKey;

    @Column(name = "fact_value", nullable = false, columnDefinition = "text")
    private String factValue;

    @Column(nullable = false, length = 16)
    private String language;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BusinessKnowledgeFact() {}

    public BusinessKnowledgeFact(
            UUID tenantId, UUID productId, String category, String factKey, String factValue, String language) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.category = category;
        this.factKey = factKey;
        this.productId = productId;
        this.factValue = factValue;
        this.language = language;
        this.status = "ACTIVE";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void archive() {
        this.status = "ARCHIVED";
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public UUID getProductId() {
        return productId;
    }

    public String getCategory() {
        return category;
    }

    public String getFactKey() {
        return factKey;
    }

    public String getFactValue() {
        return factValue;
    }

    public String getLanguage() {
        return language;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
