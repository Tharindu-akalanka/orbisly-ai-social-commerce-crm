package lk.crm.api.business.learning;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "business_learning_sessions")
public class BusinessLearningSession {
    @Id
    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(nullable = false, length = 16)
    private String language;

    @Column(nullable = false, columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private String transcript;

    @Column(name = "pending_facts", nullable = false, columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private String pendingFacts;

    @Version
    private long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BusinessLearningSession() {}

    public UUID getTenantId() {
        return tenantId;
    }

    public String getLanguage() {
        return language;
    }

    public String getTranscript() {
        return transcript;
    }

    public String getPendingFacts() {
        return pendingFacts;
    }

    public long getVersion() {
        return version;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void update(String language, String transcript, String pendingFacts) {
        this.language = language;
        this.transcript = transcript;
        this.pendingFacts = pendingFacts;
        this.updatedAt = Instant.now();
    }
}
