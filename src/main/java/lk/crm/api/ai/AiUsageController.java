package lk.crm.api.ai;

import java.util.List;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.YearMonth;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.server.ResponseStatusException;

import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/ai/usage")
public class AiUsageController {
    private final AiUsageEventRepository usageEvents;
    private final TenantAccessService tenantAccess;
    private final AiUsageFinalizationService finalizationService;

    public AiUsageController(AiUsageEventRepository usageEvents, TenantAccessService tenantAccess, AiUsageFinalizationService finalizationService) {
        this.usageEvents = usageEvents; this.tenantAccess = tenantAccess; this.finalizationService = finalizationService;
    }

    @GetMapping
    public List<AiUsageEvent> list() {
        return usageEvents.findTop100ByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId());
    }

    @GetMapping("/summary")
    public AiUsageSummaryResponse summary() {
        UUID tenantId = tenantAccess.currentTenantId();
        Instant start = YearMonth.now(ZoneOffset.UTC).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        long input = usageEvents.sumInputUnitsSince(tenantId, start);
        long output = usageEvents.sumOutputUnitsSince(tenantId, start);
        return new AiUsageSummaryResponse(YearMonth.now(ZoneOffset.UTC).toString(), input, output,
                input + output, 0, "LKR", "mock");
    }

    @PostMapping("/finalize/{period}")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public AiUsageFinalization finalizePeriod(@PathVariable String period) {
        try { return finalizationService.finalizePeriod(tenantAccess.currentTenantId(), YearMonth.parse(period)); }
        catch (java.time.DateTimeException exception) { throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Period must use YYYY-MM format"); }
    }
}
