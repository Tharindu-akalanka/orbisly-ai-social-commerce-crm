package lk.crm.api.outbox;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxEventService {
    private static final int MAX_ATTEMPTS = 10;
    private final OutboxEventRepository events;

    public OutboxEventService(OutboxEventRepository events) {
        this.events = events;
    }

    @Transactional
    public List<OutboxEvent> claimBatch(int limit) {
        int safeLimit = Math.max(1, Math.min(100, limit));
        List<OutboxEvent> ready = events.claimReady(safeLimit);
        ready.forEach(OutboxEvent::claim);
        return events.saveAll(ready);
    }

    @Transactional
    public void markPublished(UUID eventId) {
        OutboxEvent event = events.findById(eventId).orElseThrow();
        event.markPublished();
        events.save(event);
    }

    @Transactional
    public void markFailed(UUID eventId, String error) {
        OutboxEvent event = events.findById(eventId).orElseThrow();
        event.markFailure(error, MAX_ATTEMPTS);
        events.save(event);
    }

    public int dispatchBatch(int limit, OutboxEventHandler handler) {
        int processed = 0;
        for (OutboxEvent event : claimBatch(limit)) {
            try {
                handler.publish(event);
                markPublished(event.getId());
            } catch (Exception exception) {
                markFailed(event.getId(), exception.getMessage());
            }
            processed++;
        }
        return processed;
    }
}
