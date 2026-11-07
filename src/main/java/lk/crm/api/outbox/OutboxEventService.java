package lk.crm.api.outbox;

import java.util.List;
import java.util.UUID;
import lk.crm.api.system.CrmMetrics;
import lk.crm.api.tenant.TenantDatabaseContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxEventService {
    private static final int MAX_ATTEMPTS = 10;
    private final OutboxEventRepository events;
    private final CrmMetrics metrics;
    private final TenantDatabaseContext databaseContext;

    public OutboxEventService(OutboxEventRepository events, CrmMetrics metrics, TenantDatabaseContext databaseContext) {
        this.events = events;
        this.metrics = metrics;
        this.databaseContext = databaseContext;
    }

    @Transactional
    public List<OutboxEvent> claimBatch(UUID tenantId, int limit) {
        databaseContext.setTenant(tenantId);
        int safeLimit = Math.max(1, Math.min(100, limit));
        List<OutboxEvent> ready = events.claimReady(safeLimit);
        ready.forEach(OutboxEvent::claim);
        metrics.outboxClaimed(ready.size());
        return events.saveAll(ready);
    }

    @Transactional
    public void markPublished(UUID tenantId, UUID eventId) {
        databaseContext.setTenant(tenantId);
        OutboxEvent event = events.findById(eventId).orElseThrow();
        event.markPublished();
        metrics.outboxPublished();
        events.save(event);
    }

    @Transactional
    public void markFailed(UUID tenantId, UUID eventId, String error) {
        databaseContext.setTenant(tenantId);
        OutboxEvent event = events.findById(eventId).orElseThrow();
        event.markFailure(error, MAX_ATTEMPTS);
        metrics.outboxFailed(event.getStatus());
        events.save(event);
    }
}
