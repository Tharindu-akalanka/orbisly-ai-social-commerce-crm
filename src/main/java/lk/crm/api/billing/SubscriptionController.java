package lk.crm.api.billing;

import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/billing/subscription")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class SubscriptionController {
    private final TenantSubscriptionRepository subscriptions;
    private final MockSubscriptionService service;
    private final TenantAccessService tenantAccess;
    private final AuditEventService auditEvents;

    public SubscriptionController(
            TenantSubscriptionRepository subscriptions,
            MockSubscriptionService service,
            TenantAccessService tenantAccess,
            AuditEventService auditEvents) {
        this.subscriptions = subscriptions;
        this.service = service;
        this.tenantAccess = tenantAccess;
        this.auditEvents = auditEvents;
    }

    @GetMapping
    public TenantSubscription get() {
        return subscriptions
                .findByTenantId(tenantAccess.currentTenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subscription not found"));
    }

    @GetMapping("/entitlements")
    public SubscriptionEntitlements entitlements() {
        return SubscriptionEntitlements.from(get());
    }

    @PostMapping("/activate")
    @ResponseStatus(HttpStatus.CREATED)
    public TenantSubscription activate() {
        return transition("SUBSCRIPTION_ACTIVATED", service::activate);
    }

    @PostMapping("/cancel")
    public TenantSubscription cancel() {
        return transition("SUBSCRIPTION_CANCELED", service::cancel);
    }

    private TenantSubscription transition(
            String action, java.util.function.Function<UUID, TenantSubscription> operation) {
        UUID tenantId = tenantAccess.currentTenantId();
        try {
            TenantSubscription result = operation.apply(tenantId);
            auditEvents.record(
                    tenantId, action, "TENANT_SUBSCRIPTION", result.getId(), Map.of("status", result.getStatus()));
            return result;
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
    }
}
