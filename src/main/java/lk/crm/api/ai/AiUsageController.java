package lk.crm.api.ai;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/ai/usage")
public class AiUsageController {
    private final AiUsageEventRepository usageEvents;
    private final TenantAccessService tenantAccess;

    public AiUsageController(AiUsageEventRepository usageEvents, TenantAccessService tenantAccess) {
        this.usageEvents = usageEvents; this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public List<AiUsageEvent> list() {
        return usageEvents.findTop100ByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId());
    }
}
