package lk.crm.api.audit;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/audit-events")
public class AuditEventController {
    private final AuditEventRepository repository;
    private final TenantAccessService tenantAccess;

    public AuditEventController(AuditEventRepository repository, TenantAccessService tenantAccess) {
        this.repository = repository; this.tenantAccess = tenantAccess;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public List<AuditEvent> list() {
        return repository.findTop100ByTenantIdOrderByOccurredAtDesc(tenantAccess.currentTenantId());
    }
}
