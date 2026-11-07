package lk.crm.api.message;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.conversation.Conversation;
import lk.crm.api.conversation.ConversationRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MessageService {
    private final TenantAccessService tenantAccess;
    private final ConversationRepository conversations;
    private final ConversationMessageRepository messages;
    private final AuditEventService auditEvents;

    public MessageService(
            TenantAccessService tenantAccess,
            ConversationRepository conversations,
            ConversationMessageRepository messages,
            AuditEventService auditEvents) {
        this.tenantAccess = tenantAccess;
        this.conversations = conversations;
        this.messages = messages;
        this.auditEvents = auditEvents;
    }

    @Transactional
    public MessageResponse create(UUID conversationId, MessageRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        Conversation conversation = conversations
                .findByIdAndTenantId(conversationId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));
        validate(request);
        if (request.externalMessageId() != null) {
            var existing = messages.findByTenantIdAndChannelAndExternalMessageId(
                    tenantId, conversation.getChannel(), request.externalMessageId());
            if (existing.isPresent()) return MessageResponse.from(existing.get());
        }
        ConversationMessage message = messages.save(new ConversationMessage(
                tenantId,
                conversationId,
                conversation.getChannel(),
                request.direction(),
                request.messageType(),
                request.body(),
                request.attachmentMetadata(),
                request.externalMessageId()));
        conversation.touch(message.getCreatedAt());
        conversations.save(conversation);
        auditEvents.record(
                tenantId,
                "MESSAGE_CREATED",
                "CONVERSATION_MESSAGE",
                message.getId(),
                Map.of("conversationId", conversationId, "direction", request.direction()));
        return MessageResponse.from(message);
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> list(UUID conversationId) {
        UUID tenantId = tenantAccess.currentTenantId();
        conversations
                .findByIdAndTenantId(conversationId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));
        return messages.findAllByTenantIdAndConversationIdOrderByCreatedAtAsc(tenantId, conversationId).stream()
                .map(MessageResponse::from)
                .toList();
    }

    @Transactional
    public MessageResponse updateDeliveryStatus(UUID messageId, MessageDeliveryUpdateRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        ConversationMessage message = messages.findByIdAndTenantId(messageId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
        String previous = message.getDeliveryStatus();
        try {
            message.updateDeliveryStatus(request.status().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
        ConversationMessage saved = messages.save(message);
        auditEvents.record(
                tenantId,
                "MESSAGE_DELIVERY_STATUS_UPDATED",
                "CONVERSATION_MESSAGE",
                messageId,
                Map.of("oldStatus", previous, "newStatus", saved.getDeliveryStatus()));
        return MessageResponse.from(saved);
    }

    private static void validate(MessageRequest request) {
        if (!"INBOUND".equals(request.direction()) && !"OUTBOUND".equals(request.direction())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Direction must be INBOUND or OUTBOUND");
        }
        if (request.body() == null
                && (request.attachmentMetadata() == null
                        || request.attachmentMetadata().isBlank()
                        || "[]".equals(request.attachmentMetadata().trim()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Message body or attachment metadata is required");
        }
    }
}
