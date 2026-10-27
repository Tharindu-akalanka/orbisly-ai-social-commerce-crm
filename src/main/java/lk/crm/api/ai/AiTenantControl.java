package lk.crm.api.ai;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ai_tenant_controls")
public class AiTenantControl {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, unique = true) private UUID tenantId;
    @Column(nullable = false) private boolean enabled;
    @Column(name = "kill_switch", nullable = false) private boolean killSwitch;
    @Column(name = "monthly_unit_limit", nullable = false) private long monthlyUnitLimit;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected AiTenantControl() { }

    public AiTenantControl(UUID tenantId, boolean enabled, boolean killSwitch, long monthlyUnitLimit) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.enabled = enabled;
        this.killSwitch = killSwitch; this.monthlyUnitLimit = monthlyUnitLimit; this.updatedAt = Instant.now();
    }

    public void update(boolean enabled, boolean killSwitch, long monthlyUnitLimit) {
        if (monthlyUnitLimit < 0) throw new IllegalArgumentException("Monthly AI unit limit cannot be negative");
        this.enabled = enabled; this.killSwitch = killSwitch; this.monthlyUnitLimit = monthlyUnitLimit; this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public boolean isEnabled() { return enabled; }
    public boolean isKillSwitch() { return killSwitch; }
    public long getMonthlyUnitLimit() { return monthlyUnitLimit; }
    public Instant getUpdatedAt() { return updatedAt; }
}
