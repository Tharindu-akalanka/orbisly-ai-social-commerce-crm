package lk.crm.api.channel;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/channel-connections")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class ChannelConnectionController {
    private static final java.util.Set<String> ALLOWED_PROVIDERS = java.util.Set.of("WHATSAPP", "MESSENGER", "TEST");
    private final TenantAccessService tenantAccess;
    private final ChannelConnectionRepository connections;
    private final AuditEventService auditEvents;

    public ChannelConnectionController(
            TenantAccessService tenantAccess, ChannelConnectionRepository connections, AuditEventService auditEvents) {
        this.tenantAccess = tenantAccess;
        this.connections = connections;
        this.auditEvents = auditEvents;
    }

    @GetMapping
    public List<ChannelConnection> list() {
        return connections.findAllByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChannelConnection create(@Valid @RequestBody ChannelConnectionRequest request) {
        String provider = request.provider().toUpperCase(Locale.ROOT);
        if (!ALLOWED_PROVIDERS.contains(provider))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported provider");
        if (connections.existsByTenantIdAndProviderAndExternalAccountId(
                tenantAccess.currentTenantId(), provider, request.externalAccountId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Channel account is already connected");
        }
        return connections.save(new ChannelConnection(
                tenantAccess.currentTenantId(), provider, request.externalAccountId(), request.credentialReference()));
    }

    @PatchMapping("/{connectionId}")
    public ChannelConnection update(
            @PathVariable java.util.UUID connectionId, @Valid @RequestBody ChannelConnectionUpdateRequest request) {
        java.util.UUID tenantId = tenantAccess.currentTenantId();
        if (request.credentialReference() == null && request.status() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one field is required");
        ChannelConnection connection = connections
                .findByIdAndTenantId(connectionId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Channel connection not found"));
        String oldStatus = connection.getStatus();
        try {
            connection.update(request.credentialReference(), request.status());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
        ChannelConnection saved = connections.save(connection);
        auditEvents.record(
                tenantId,
                "CHANNEL_CONNECTION_UPDATED",
                "CHANNEL_CONNECTION",
                connectionId,
                Map.of("provider", saved.getProvider(), "oldStatus", oldStatus, "newStatus", saved.getStatus()));
        return saved;
    }
}
