package lk.crm.api.message;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessage, UUID> {
    List<ConversationMessage> findAllByTenantIdAndConversationIdOrderByCreatedAtAsc(UUID tenantId, UUID conversationId);
    Optional<ConversationMessage> findByTenantIdAndChannelAndExternalMessageId(UUID tenantId, String channel, String externalMessageId);
    Optional<ConversationMessage> findByIdAndTenantId(UUID id, UUID tenantId);
}
