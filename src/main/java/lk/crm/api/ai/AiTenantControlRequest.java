package lk.crm.api.ai;

import jakarta.validation.constraints.Min;

public record AiTenantControlRequest(
        Boolean enabled,
        Boolean killSwitch,
        @Min(0) Long monthlyUnitLimit) { }
