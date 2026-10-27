package lk.crm.api.business;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "business_profiles")
public class BusinessProfile {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, unique = true) private UUID tenantId;
    @Column(name = "business_name", nullable = false, length = 160) private String businessName;
    @Column(length = 2000) private String description;
    @Column(name = "supported_languages", nullable = false, columnDefinition = "jsonb") @JdbcTypeCode(SqlTypes.JSON) private String supportedLanguages;
    @Column(name = "reply_tone", nullable = false, length = 32) private String replyTone;
    @Column(name = "custom_rules", nullable = false, columnDefinition = "jsonb") @JdbcTypeCode(SqlTypes.JSON) private String customRules;
    @Column(name = "enabled_actions", nullable = false, columnDefinition = "jsonb") @JdbcTypeCode(SqlTypes.JSON) private String enabledActions;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected BusinessProfile() { }

    public BusinessProfile(UUID tenantId, String businessName, String description, String supportedLanguages, String replyTone, String customRules, String enabledActions) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.businessName = businessName; this.description = description;
        this.supportedLanguages = defaultJson(supportedLanguages, "[\"en\"]"); this.replyTone = replyTone;
        this.customRules = defaultJson(customRules, "{}"); this.enabledActions = defaultJson(enabledActions, "[]"); this.updatedAt = Instant.now();
    }

    private static String defaultJson(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }
    public void update(String businessName, String description, String supportedLanguages, String replyTone,
                       String customRules, String enabledActions) {
        this.businessName = businessName; this.description = description;
        this.supportedLanguages = defaultJson(supportedLanguages, "[\"en\"]"); this.replyTone = replyTone;
        this.customRules = defaultJson(customRules, "{}"); this.enabledActions = defaultJson(enabledActions, "[]");
        this.updatedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getBusinessName() { return businessName; }
    public String getDescription() { return description; }
    public String getSupportedLanguages() { return supportedLanguages; }
    public String getReplyTone() { return replyTone; }
    public String getCustomRules() { return customRules; }
    public String getEnabledActions() { return enabledActions; }
    public Instant getUpdatedAt() { return updatedAt; }
}
