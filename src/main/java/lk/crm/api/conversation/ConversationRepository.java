package lk.crm.api.conversation;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
    List<Conversation> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);
    Page<Conversation> findAllByTenantId(UUID tenantId, Pageable pageable);
    Optional<Conversation> findByIdAndTenantId(UUID id, UUID tenantId);

    @Query(value = "SELECT c.* FROM conversations c WHERE c.tenant_id = :tenantId "
            + "AND (:query = '' OR lower(c.channel) LIKE lower(concat('%', :query, '%')) "
            + "OR lower(c.status) LIKE lower(concat('%', :query, '%')) "
            + "OR c.labels::text ILIKE concat('%', :query, '%') "
            + "OR EXISTS (SELECT 1 FROM conversation_messages m WHERE m.conversation_id = c.id AND lower(coalesce(m.body, '')) LIKE lower(concat('%', :query, '%')))) "
            + "AND (:status = '' OR c.status = :status) AND (:channel = '' OR c.channel = :channel) "
            + "ORDER BY c.created_at DESC LIMIT :limit", nativeQuery = true)
    List<Conversation> search(@Param("tenantId") UUID tenantId, @Param("query") String query,
                              @Param("status") String status, @Param("channel") String channel,
                              @Param("limit") int limit);
}
