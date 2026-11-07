package lk.crm.api.outbox;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConsumerInboxRepository extends JpaRepository<ConsumerInboxRecord, UUID> {
    @Modifying
    @Query(
            value = "INSERT INTO consumer_inbox (id, tenant_id, event_id, event_type, payload, status, received_at) "
                    + "VALUES (:id, :tenantId, :eventId, :eventType, CAST(:payload AS jsonb), 'PROCESSING', CURRENT_TIMESTAMP) "
                    + "ON CONFLICT (tenant_id, event_id) DO NOTHING",
            nativeQuery = true)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("tenantId") UUID tenantId,
            @Param("eventId") UUID eventId,
            @Param("eventType") String eventType,
            @Param("payload") String payload);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            "select record from ConsumerInboxRecord record where record.tenantId = :tenantId and record.eventId = :eventId")
    Optional<ConsumerInboxRecord> findForUpdate(@Param("tenantId") UUID tenantId, @Param("eventId") UUID eventId);
}
