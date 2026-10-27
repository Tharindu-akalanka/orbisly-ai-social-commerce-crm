package lk.crm.api.ai;

import java.time.Instant;

public record AiTenantControlResponse(boolean enabled, boolean killSwitch, long monthlyUnitLimit, Instant updatedAt) {
    static AiTenantControlResponse from(AiTenantControl control) {
        return new AiTenantControlResponse(control.isEnabled(), control.isKillSwitch(), control.getMonthlyUnitLimit(), control.getUpdatedAt());
    }
}
