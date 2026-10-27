package lk.crm.api.billing;

import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tenant_subscriptions")
public class TenantSubscription {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, unique = true) private UUID tenantId;
    @Column(name = "plan_code", nullable = false, length = 32) private String planCode;
    @Column(nullable = false, length = 32) private String status;
    @Column(name = "base_amount_minor", nullable = false) private long baseAmountMinor;
    @Column(nullable = false, length = 3) private String currency;
    @Column(name = "billing_day", nullable = false) private int billingDay;
    @Column(name = "next_billing_period", length = 7) private String nextBillingPeriod;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    protected TenantSubscription() { }
    public TenantSubscription(UUID tenantId) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.planCode = "STARTER"; this.status = "ACTIVE";
        this.baseAmountMinor = 200000; this.currency = "LKR"; this.billingDay = 1;
        this.nextBillingPeriod = YearMonth.now(java.time.ZoneOffset.UTC).plusMonths(1).toString();
        this.createdAt = Instant.now(); this.updatedAt = this.createdAt;
    }
    public void cancel() { if ("CANCELED".equals(status)) return; status = "CANCELED"; updatedAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getPlanCode() { return planCode; }
    public String getStatus() { return status; }
    public long getBaseAmountMinor() { return baseAmountMinor; }
    public String getCurrency() { return currency; }
    public int getBillingDay() { return billingDay; }
    public String getNextBillingPeriod() { return nextBillingPeriod; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
