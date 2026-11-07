package lk.crm.api.customer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "customers")
public class Customer {
    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "display_name", nullable = false, length = 160)
    private String displayName;

    @Column(length = 254)
    private String email;

    @Column(length = 32)
    private String phone;

    @Column(name = "preferred_language", nullable = false, length = 16)
    private String preferredLanguage;

    @Column(nullable = false, length = 32)
    private String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String tags;

    @Column(name = "assigned_user_id")
    private UUID assignedUserId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "communication_preferences", nullable = false, columnDefinition = "jsonb")
    private String communicationPreferences;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Customer() {}

    public Customer(UUID tenantId, String displayName, String email, String phone, String preferredLanguage) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.displayName = displayName;
        this.email = email;
        this.phone = phone;
        this.preferredLanguage = preferredLanguage;
        this.status = "ACTIVE";
        this.createdAt = Instant.now();
        this.tags = "[]";
        this.communicationPreferences = "{}";
    }

    public void updateOrganization(String tags, UUID assignedUserId) {
        this.tags = tags == null || tags.isBlank() ? "[]" : tags;
        this.assignedUserId = assignedUserId;
    }

    public void updateProfile(String displayName, String email, String phone, String preferredLanguage) {
        if (displayName != null) this.displayName = displayName;
        if (email != null) this.email = email.isBlank() ? null : email;
        if (phone != null) this.phone = phone.isBlank() ? null : phone;
        if (preferredLanguage != null) this.preferredLanguage = preferredLanguage;
    }

    public void updateCommunicationPreferences(String preferences) {
        this.communicationPreferences = preferences == null || preferences.isBlank() ? "{}" : preferences;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getPreferredLanguage() {
        return preferredLanguage;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getTags() {
        return tags;
    }

    public UUID getAssignedUserId() {
        return assignedUserId;
    }

    public String getCommunicationPreferences() {
        return communicationPreferences;
    }
}
