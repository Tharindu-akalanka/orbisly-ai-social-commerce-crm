package lk.crm.api.outbox;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    List<OutboxEvent> findTop100ByStatusAndAvailableAtLessThanEqualOrderByCreatedAtAsc(String status, Instant now);

    @Query(value = "SELECT * FROM outbox_events WHERE ((status IN ('PENDING', 'RETRY') AND available_at <= CURRENT_TIMESTAMP) "
            + "OR (status = 'PROCESSING' AND locked_at <= CURRENT_TIMESTAMP - INTERVAL '10 minutes')) "
            + "ORDER BY created_at ASC LIMIT :limit FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<OutboxEvent> claimReady(@Param("limit") int limit);
}
