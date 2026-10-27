package lk.crm.api.ai;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ai_usage_events")
public class AiUsageEvent {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "conversation_id") private UUID conversationId;
    @Column(nullable = false, length = 64) private String provider;
    @Column(nullable = false, length = 128) private String model;
    @Column(name = "input_units", nullable = false) private long inputUnits;
    @Column(name = "output_units", nullable = false) private long outputUnits;
    @Column(name = "cost_minor", nullable = false) private long costMinor;
    @Column(nullable = false, length = 3) private String currency;
    @Column(nullable = false, length = 32) private String status;
    @Column(name = "knowledge_version", length = 64) private String knowledgeVersion;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected AiUsageEvent() { }
    public AiUsageEvent(UUID tenantId, UUID conversationId, String provider, String model, long inputUnits,
                        long outputUnits, long costMinor, String currency, String status, String knowledgeVersion) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.conversationId = conversationId;
        this.provider = provider; this.model = model; this.inputUnits = inputUnits; this.outputUnits = outputUnits;
        this.costMinor = costMinor; this.currency = currency; this.status = status; this.knowledgeVersion = knowledgeVersion;
        this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getConversationId() { return conversationId; }
    public String getProvider() { return provider; }
    public String getModel() { return model; }
    public long getInputUnits() { return inputUnits; }
    public long getOutputUnits() { return outputUnits; }
    public long getCostMinor() { return costMinor; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public String getKnowledgeVersion() { return knowledgeVersion; }
    public Instant getCreatedAt() { return createdAt; }
}
