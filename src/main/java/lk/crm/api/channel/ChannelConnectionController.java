package lk.crm.api.channel;

import java.util.List;
import java.util.Locale;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/channel-connections")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class ChannelConnectionController {
    private static final java.util.Set<String> ALLOWED_PROVIDERS = java.util.Set.of("WHATSAPP", "MESSENGER", "TEST");
    private final TenantAccessService tenantAccess;
    private final ChannelConnectionRepository connections;

    public ChannelConnectionController(TenantAccessService tenantAccess, ChannelConnectionRepository connections) {
        this.tenantAccess = tenantAccess; this.connections = connections;
    }

    @GetMapping
    public List<ChannelConnection> list() {
        return connections.findAllByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChannelConnection create(@Valid @RequestBody ChannelConnectionRequest request) {
        String provider = request.provider().toUpperCase(Locale.ROOT);
        if (!ALLOWED_PROVIDERS.contains(provider)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported provider");
        if (connections.existsByTenantIdAndProviderAndExternalAccountId(tenantAccess.currentTenantId(), provider, request.externalAccountId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Channel account is already connected");
        }
        return connections.save(new ChannelConnection(tenantAccess.currentTenantId(), provider,
                request.externalAccountId(), request.credentialReference()));
    }
}
