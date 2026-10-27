package lk.crm.api.media;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "media_assets")
public class MediaAsset {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "product_id", nullable = false) private UUID productId;
    @Column(name = "object_key", nullable = false, unique = true, length = 500) private String objectKey;
    @Column(name = "original_filename", nullable = false, length = 255) private String originalFilename;
    @Column(name = "content_type", nullable = false, length = 120) private String contentType;
    @Column(name = "size_bytes", nullable = false) private long sizeBytes;
    @Column(nullable = false, length = 64) private String sha256;
    @Column(nullable = false, length = 32) private String status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected MediaAsset() { }

    public MediaAsset(UUID tenantId, UUID productId, String objectKey, String originalFilename,
                      String contentType, long sizeBytes, String sha256) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.productId = productId;
        this.objectKey = objectKey; this.originalFilename = originalFilename; this.contentType = contentType;
        this.sizeBytes = sizeBytes; this.sha256 = sha256; this.status = "PENDING_SCAN"; this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProductId() { return productId; }
    public String getObjectKey() { return objectKey; }
    public String getOriginalFilename() { return originalFilename; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public String getSha256() { return sha256; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void updateScanStatus(String nextStatus) {
        if (!java.util.Set.of("CLEAN", "QUARANTINED", "SCAN_FAILED").contains(nextStatus))
            throw new IllegalArgumentException("Unsupported media scan status");
        if ("QUARANTINED".equals(status) && "CLEAN".equals(nextStatus))
            throw new IllegalStateException("Quarantined media requires a new scan before release");
        status = nextStatus;
    }
}
