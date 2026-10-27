package lk.crm.api.conversation;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "conversation_notes")
public class ConversationNote {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "conversation_id", nullable = false) private UUID conversationId;
    @Column(name = "author_id") private UUID authorId;
    @Column(nullable = false, columnDefinition = "text") private String body;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected ConversationNote() { }
    public ConversationNote(UUID tenantId, UUID conversationId, UUID authorId, String body) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.conversationId = conversationId;
        this.authorId = authorId; this.body = body; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getConversationId() { return conversationId; }
    public UUID getAuthorId() { return authorId; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}
