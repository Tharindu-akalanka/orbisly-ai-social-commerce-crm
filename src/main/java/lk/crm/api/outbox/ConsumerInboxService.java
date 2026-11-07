package lk.crm.api.outbox;

import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Runs a database-only consumer effect once per tenant/event pair. The caller must establish
 * the PostgreSQL tenant context before invoking this service. Remote effects belong in an outbox.
 */
@Service
public class ConsumerInboxService {
    private final ConsumerInboxRepository inbox;

    public ConsumerInboxService(ConsumerInboxRepository inbox) {
        this.inbox = inbox;
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean processOnce(
            UUID tenantId, UUID eventId, String eventType, String payload, ConsumerInboxHandler handler)
            throws Exception {
        inbox.insertIfAbsent(UUID.randomUUID(), tenantId, eventId, eventType, payload);
        ConsumerInboxRecord record = inbox.findForUpdate(tenantId, eventId)
                .orElseThrow(() -> new IllegalStateException("Consumer inbox record was not created"));
        if (!Objects.equals(record.getEventType(), eventType) || !Objects.equals(record.getPayload(), payload)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Event ID was already used with a different payload");
        }
        if ("PROCESSED".equals(record.getStatus())) return false;
        if (!"PROCESSING".equals(record.getStatus()))
            throw new IllegalStateException("Consumer inbox state is invalid");

        handler.process(record);
        record.markProcessed();
        inbox.save(record);
        return true;
    }
}
