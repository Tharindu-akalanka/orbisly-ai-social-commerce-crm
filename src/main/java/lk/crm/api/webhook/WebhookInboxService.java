package lk.crm.api.webhook;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.List;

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

    @Transactional
    public List<WebhookInboxEvent> claimBatch(int limit) {
        List<WebhookInboxEvent> ready = repository.claimReady(Math.max(1, Math.min(limit, 100)));
        ready.forEach(WebhookInboxEvent::claim);
        return repository.saveAll(ready);
    }

    @Transactional
    public void markProcessed(UUID eventId) {
        WebhookInboxEvent event = repository.findById(eventId).orElseThrow();
        event.markProcessed(); repository.save(event);
    }

    @Transactional
    public void markFailed(UUID eventId, String error) {
        WebhookInboxEvent event = repository.findById(eventId).orElseThrow();
        event.markFailure(error, 10); repository.save(event);
    }

    public int dispatchBatch(int limit, WebhookEventHandler handler) {
        int processed = 0;
        for (WebhookInboxEvent event : claimBatch(limit)) {
            try { handler.process(event); markProcessed(event.getId()); }
            catch (Exception exception) { markFailed(event.getId(), exception.getMessage()); }
            processed++;
        }
        return processed;
    }
}
