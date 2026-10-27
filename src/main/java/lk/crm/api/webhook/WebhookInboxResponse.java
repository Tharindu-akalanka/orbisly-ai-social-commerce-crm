package lk.crm.api.webhook;

import java.time.Instant;
import java.util.UUID;

public record WebhookInboxResponse(UUID id, String channel, String externalEventId, String status,
                                   boolean duplicate, Instant receivedAt) {
    static WebhookInboxResponse from(WebhookInboxEvent event, boolean duplicate) {
        return new WebhookInboxResponse(event.getId(), event.getChannel(), event.getExternalEventId(),
                event.getStatus(), duplicate, event.getReceivedAt());
    }
}
