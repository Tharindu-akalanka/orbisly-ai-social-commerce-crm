package lk.crm.api.webhook;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;

public interface WebhookInboxRepository extends JpaRepository<WebhookInboxEvent, UUID> {
    Optional<WebhookInboxEvent> findByTenantIdAndChannelAndExternalEventId(UUID tenantId, String channel, String externalEventId);
    @Query(value = "SELECT * FROM webhook_inbox WHERE ((status IN ('PENDING','RETRY')) OR (status='PROCESSING' AND locked_at <= CURRENT_TIMESTAMP - INTERVAL '10 minutes')) ORDER BY received_at ASC LIMIT :limit FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<WebhookInboxEvent> claimReady(@Param("limit") int limit);
}
