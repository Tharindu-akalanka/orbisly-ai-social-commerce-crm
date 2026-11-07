package lk.crm.api.ai;

import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai/control")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class AiTenantControlController {
    private final TenantAccessService tenantAccess;
    private final AiTenantControlRepository controls;
    private final AuditEventService auditEvents;

    public AiTenantControlController(
            TenantAccessService tenantAccess, AiTenantControlRepository controls, AuditEventService auditEvents) {
        this.tenantAccess = tenantAccess;
        this.controls = controls;
        this.auditEvents = auditEvents;
    }

    @GetMapping
    public AiTenantControlResponse get() {
        return AiTenantControlResponse.from(controls.findByTenantId(tenantAccess.currentTenantId())
                .orElseGet(() -> new AiTenantControl(tenantAccess.currentTenantId(), true, false, 0)));
    }

    @PutMapping
    public AiTenantControlResponse update(@Valid @RequestBody AiTenantControlRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        AiTenantControl control =
                controls.findByTenantId(tenantId).orElseGet(() -> new AiTenantControl(tenantId, true, false, 0));
        control.update(
                request.enabled() == null ? control.isEnabled() : request.enabled(),
                request.killSwitch() == null ? control.isKillSwitch() : request.killSwitch(),
                request.monthlyUnitLimit() == null ? control.getMonthlyUnitLimit() : request.monthlyUnitLimit());
        AiTenantControl saved = controls.save(control);
        auditEvents.record(
                tenantId,
                "AI_CONTROL_UPDATED",
                "AI_TENANT_CONTROL",
                saved.getId(),
                Map.of(
                        "enabled",
                        saved.isEnabled(),
                        "killSwitch",
                        saved.isKillSwitch(),
                        "monthlyUnitLimit",
                        saved.getMonthlyUnitLimit()));
        return AiTenantControlResponse.from(saved);
    }
}
