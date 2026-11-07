package lk.crm.api.outbox;

import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class OutboxEventDispatcher {
    private final OutboxEventService outbox;

    public OutboxEventDispatcher(OutboxEventService outbox) {
        this.outbox = outbox;
    }

    public int dispatchBatch(UUID tenantId, int limit, OutboxEventHandler handler) {
        var claimed = outbox.claimBatch(tenantId, limit);
        for (OutboxEvent event : claimed) {
            try {
                handler.publish(event);
            } catch (Exception exception) {
                outbox.markFailed(tenantId, event.getId(), exception.getMessage());
                continue;
            }
            // Keep acknowledgement failure outside the publish catch. If the broker accepted the
            // message but Postgres is unavailable, lease recovery will redeliver it at least once.
            outbox.markPublished(tenantId, event.getId());
        }
        return claimed.size();
    }
}
