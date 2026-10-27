package lk.crm.api.webhook;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WebhookInboxRepository extends JpaRepository<WebhookInboxEvent, UUID> {
    Optional<WebhookInboxEvent> findByTenantIdAndChannelAndExternalEventId(UUID tenantId, String channel, String externalEventId);
}
