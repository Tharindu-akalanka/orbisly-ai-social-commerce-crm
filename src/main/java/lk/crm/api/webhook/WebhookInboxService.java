package lk.crm.api.webhook;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lk.crm.api.tenant.TenantAccessService;

@Service
public class WebhookInboxService {
    private static final Set<String> TEST_CHANNELS = Set.of("TEST", "WHATSAPP", "MESSENGER");
    private final TenantAccessService tenantAccess;
    private final WebhookInboxRepository repository;

    public WebhookInboxService(TenantAccessService tenantAccess, WebhookInboxRepository repository) {
        this.tenantAccess = tenantAccess; this.repository = repository;
    }

    @Transactional
    public WebhookInboxResponse acceptTestEvent(String channel, WebhookInboxRequest request) {
        String normalized = channel.toUpperCase(Locale.ROOT);
        if (!TEST_CHANNELS.contains(normalized)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported channel");
        UUID tenantId = tenantAccess.currentTenantId();
        var existing = repository.findByTenantIdAndChannelAndExternalEventId(tenantId, normalized, request.externalEventId());
        if (existing.isPresent()) return WebhookInboxResponse.from(existing.get(), true);
        WebhookInboxEvent saved = repository.save(new WebhookInboxEvent(tenantId, normalized,
                request.externalEventId(), request.payload()));
        return WebhookInboxResponse.from(saved, false);
    }
}
