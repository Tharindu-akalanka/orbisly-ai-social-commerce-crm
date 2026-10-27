package lk.crm.api.message;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "conversation_messages", uniqueConstraints = @UniqueConstraint(
        name = "uq_message_external_id", columnNames = {"tenant_id", "channel", "external_message_id"}))
public class ConversationMessage {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "conversation_id", nullable = false) private UUID conversationId;
    @Column(nullable = false, length = 32) private String channel;
    @Column(nullable = false, length = 16) private String direction;
    @Column(name = "message_type", nullable = false, length = 32) private String messageType;
    @Column(columnDefinition = "text") private String body;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attachment_metadata", nullable = false, columnDefinition = "jsonb") private String attachmentMetadata;
    @Column(name = "external_message_id", length = 255) private String externalMessageId;
    @Column(name = "delivery_status", nullable = false, length = 32) private String deliveryStatus;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected ConversationMessage() { }
    public ConversationMessage(UUID tenantId, UUID conversationId, String channel, String direction,
                               String messageType, String body, String attachmentMetadata, String externalMessageId) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.conversationId = conversationId;
        this.channel = channel; this.direction = direction; this.messageType = messageType; this.body = body;
        this.attachmentMetadata = attachmentMetadata == null || attachmentMetadata.isBlank() ? "[]" : attachmentMetadata;
        this.externalMessageId = externalMessageId; this.deliveryStatus = "OUTBOUND".equals(direction) ? "QUEUED" : "RECEIVED"; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getConversationId() { return conversationId; }
    public String getChannel() { return channel; }
    public String getDirection() { return direction; }
    public String getMessageType() { return messageType; }
    public String getBody() { return body; }
    public String getAttachmentMetadata() { return attachmentMetadata; }
    public String getExternalMessageId() { return externalMessageId; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateDeliveryStatus(String nextStatus) {
        if (!java.util.Set.of("QUEUED", "SENT", "DELIVERED", "FAILED", "UNKNOWN").contains(nextStatus))
            throw new IllegalArgumentException("Unsupported delivery status");
        if (!"OUTBOUND".equals(direction)) throw new IllegalStateException("Inbound messages do not have outbound delivery status");
        if ("DELIVERED".equals(deliveryStatus) || "FAILED".equals(deliveryStatus)) {
            if (!deliveryStatus.equals(nextStatus)) throw new IllegalStateException("Delivery status is terminal");
            return;
        }
        int currentRank = deliveryRank(deliveryStatus);
        int nextRank = deliveryRank(nextStatus);
        if (nextRank < currentRank && !"UNKNOWN".equals(nextStatus))
            throw new IllegalStateException("Delivery status cannot move backwards");
        deliveryStatus = nextStatus;
    }

    private static int deliveryRank(String status) {
        return switch (status) { case "QUEUED" -> 1; case "SENT" -> 2; case "UNKNOWN" -> 2; case "DELIVERED", "FAILED" -> 3; default -> 0; };
    }
}
