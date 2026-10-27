package lk.crm.api.business;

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
@Table(name = "business_profile_versions", uniqueConstraints = @UniqueConstraint(
        name = "uq_business_profile_version", columnNames = {"tenant_id", "version_number"}))
public class BusinessProfileVersion {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "version_number", nullable = false) private int versionNumber;
    @Column(name = "business_name", nullable = false, length = 160) private String businessName;
    @Column(length = 2000) private String description;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "supported_languages", nullable = false, columnDefinition = "jsonb") private String supportedLanguages;
    @Column(name = "reply_tone", nullable = false, length = 32) private String replyTone;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "custom_rules", nullable = false, columnDefinition = "jsonb") private String customRules;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "enabled_actions", nullable = false, columnDefinition = "jsonb") private String enabledActions;
    @Column(nullable = false, length = 32) private String status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected BusinessProfileVersion() { }
    public BusinessProfileVersion(UUID tenantId, int versionNumber, String businessName, String description,
                                  String supportedLanguages, String replyTone, String customRules, String enabledActions) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.versionNumber = versionNumber;
        this.businessName = businessName; this.description = description; this.supportedLanguages = supportedLanguages;
        this.replyTone = replyTone; this.customRules = customRules; this.enabledActions = enabledActions;
        this.status = "PUBLISHED"; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public int getVersionNumber() { return versionNumber; }
    public String getBusinessName() { return businessName; }
    public String getDescription() { return description; }
    public String getSupportedLanguages() { return supportedLanguages; }
    public String getReplyTone() { return replyTone; }
    public String getCustomRules() { return customRules; }
    public String getEnabledActions() { return enabledActions; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
