package lk.crm.api.ai;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import lk.crm.api.system.CrmMetrics;

@Service
public class AiTenantControlService {
    private final AiTenantControlRepository controls;
    private final AiUsageEventRepository usageEvents;
    private final CrmMetrics metrics;

    public AiTenantControlService(AiTenantControlRepository controls, AiUsageEventRepository usageEvents, CrmMetrics metrics) {
        this.controls = controls; this.usageEvents = usageEvents; this.metrics = metrics;
    }

    public AiTenantControl getOrDefault(UUID tenantId) {
        return controls.findByTenantId(tenantId).orElseGet(() -> new AiTenantControl(tenantId, true, false, 0));
    }

    @Transactional
    public void enforce(UUID tenantId, long requestedUnits) {
        AiTenantControl control = controls.findByTenantIdForUpdate(tenantId)
                .orElseGet(() -> new AiTenantControl(tenantId, true, false, 0));
        if (!control.isEnabled() || control.isKillSwitch()) {
            metrics.aiBlocked(control.isKillSwitch() ? "kill_switch" : "disabled");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AI features are temporarily disabled for this tenant");
        }
        long limit = control.getMonthlyUnitLimit();
        if (limit == 0) return;
        long used = usageEvents.sumUnitsSince(tenantId, monthStart());
        if (requestedUnits > limit - used) {
            metrics.aiBlocked("monthly_limit");
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Monthly AI usage limit reached");
        }
    }

    private static Instant monthStart() {
        return ZonedDateTime.now(ZoneOffset.UTC).withDayOfMonth(1).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
