package lk.crm.api.ai;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "ai_usage_finalizations", uniqueConstraints = @UniqueConstraint(name = "uq_ai_usage_finalization_period", columnNames = {"tenant_id", "billing_period"}))
public class AiUsageFinalization {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "billing_period", nullable = false, length = 7) private String billingPeriod;
    @Column(name = "input_units", nullable = false) private long inputUnits;
    @Column(name = "output_units", nullable = false) private long outputUnits;
    @Column(name = "total_units", nullable = false) private long totalUnits;
    @Column(name = "cost_minor", nullable = false) private long costMinor;
    @Column(nullable = false, length = 3) private String currency;
    @Column(nullable = false, length = 32) private String status;
    @Column(name = "finalized_at", nullable = false) private Instant finalizedAt;
    protected AiUsageFinalization() { }
    public AiUsageFinalization(UUID tenantId, String billingPeriod, long inputUnits, long outputUnits) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.billingPeriod = billingPeriod;
        this.inputUnits = inputUnits; this.outputUnits = outputUnits; this.totalUnits = Math.addExact(inputUnits, outputUnits);
        this.costMinor = 0; this.currency = "LKR"; this.status = "FINALIZED"; this.finalizedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getBillingPeriod() { return billingPeriod; }
    public long getInputUnits() { return inputUnits; }
    public long getOutputUnits() { return outputUnits; }
    public long getTotalUnits() { return totalUnits; }
    public long getCostMinor() { return costMinor; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public Instant getFinalizedAt() { return finalizedAt; }
}
