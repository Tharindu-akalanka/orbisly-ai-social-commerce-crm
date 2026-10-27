package lk.crm.api.message;

import java.time.Instant;
import java.util.UUID;

public record MessageResponse(UUID id, UUID conversationId, String channel, String direction, String messageType,
                              String body, String attachmentMetadata, String externalMessageId,
                              String deliveryStatus, Instant createdAt) {
    static MessageResponse from(ConversationMessage message) {
        return new MessageResponse(message.getId(), message.getConversationId(), message.getChannel(), message.getDirection(),
                message.getMessageType(), message.getBody(), message.getAttachmentMetadata(), message.getExternalMessageId(),
                message.getDeliveryStatus(), message.getCreatedAt());
    }
}
