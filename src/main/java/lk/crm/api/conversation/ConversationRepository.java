package lk.crm.api.conversation;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
    List<Conversation> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);
    Page<Conversation> findAllByTenantId(UUID tenantId, Pageable pageable);
    Optional<Conversation> findByIdAndTenantId(UUID id, UUID tenantId);
}
