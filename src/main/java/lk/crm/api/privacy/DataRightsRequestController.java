package lk.crm.api.privacy;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/privacy/data-rights")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class DataRightsRequestController {
    private final DataRightsRequestRepository requests;
    private final TenantAccessService tenantAccess;
    private final AuditEventService auditEvents;

    public DataRightsRequestController(
            DataRightsRequestRepository requests, TenantAccessService tenantAccess, AuditEventService auditEvents) {
        this.requests = requests;
        this.tenantAccess = tenantAccess;
        this.auditEvents = auditEvents;
    }

    @GetMapping
    public List<DataRightsRequest> list() {
        return requests.findAllByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DataRightsRequest create(@Valid @RequestBody DataRightsRequestCreate input) {
        UUID tenantId = tenantAccess.currentTenantId();
        String type = input.requestType().toUpperCase(Locale.ROOT);
        if (!java.util.Set.of("EXPORT", "CORRECTION", "DELETION").contains(type))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported data-rights request type");
        var existing = requests.findByTenantIdAndIdempotencyKey(tenantId, input.idempotencyKey());
        if (existing.isPresent()) {
            if (!existing.get().getRequestType().equals(type))
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Idempotency key belongs to another request type");
            return existing.get();
        }
        UUID actor =
                SecurityContextHolder.getContext().getAuthentication().getPrincipal() instanceof UUID id ? id : null;
        DataRightsRequest saved =
                requests.save(new DataRightsRequest(tenantId, type, input.idempotencyKey(), input.reason(), actor));
        auditEvents.record(
                tenantId, "DATA_RIGHTS_REQUEST_CREATED", "DATA_RIGHTS_REQUEST", saved.getId(), Map.of("type", type));
        return saved;
    }

    @PatchMapping("/{requestId}")
    public DataRightsRequest update(@PathVariable UUID requestId, @Valid @RequestBody DataRightsStatusUpdate input) {
        UUID tenantId = tenantAccess.currentTenantId();
        DataRightsRequest request = requests.findByIdAndTenantId(requestId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Data-rights request not found"));
        try {
            if (input.legalHold() != null) request.setLegalHold(input.legalHold());
            request.updateStatus(input.status().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
        DataRightsRequest saved = requests.save(request);
        auditEvents.record(
                tenantId,
                "DATA_RIGHTS_REQUEST_UPDATED",
                "DATA_RIGHTS_REQUEST",
                requestId,
                Map.of("status", saved.getStatus(), "legalHold", saved.isLegalHold()));
        return saved;
    }
}
