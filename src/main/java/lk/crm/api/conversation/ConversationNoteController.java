package lk.crm.api.conversation;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/conversations/{conversationId}/notes")
public class ConversationNoteController {
    private final ConversationRepository conversations;
    private final ConversationNoteRepository notes;
    private final TenantAccessService tenantAccess;
    private final AuditEventService auditEvents;

    public ConversationNoteController(
            ConversationRepository conversations,
            ConversationNoteRepository notes,
            TenantAccessService tenantAccess,
            AuditEventService auditEvents) {
        this.conversations = conversations;
        this.notes = notes;
        this.tenantAccess = tenantAccess;
        this.auditEvents = auditEvents;
    }

    @GetMapping
    public List<ConversationNote> list(@PathVariable UUID conversationId) {
        UUID tenantId = tenantAccess.currentTenantId();
        ensureConversation(tenantId, conversationId);
        return notes.findAllByTenantIdAndConversationIdOrderByCreatedAtAsc(tenantId, conversationId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationNote create(
            @PathVariable UUID conversationId, @Valid @RequestBody ConversationNoteRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        ensureConversation(tenantId, conversationId);
        UUID authorId =
                SecurityContextHolder.getContext().getAuthentication().getPrincipal() instanceof UUID id ? id : null;
        ConversationNote note = notes.save(new ConversationNote(tenantId, conversationId, authorId, request.body()));
        auditEvents.record(
                tenantId,
                "CONVERSATION_NOTE_CREATED",
                "CONVERSATION_NOTE",
                note.getId(),
                Map.of("conversationId", conversationId));
        return note;
    }

    private void ensureConversation(UUID tenantId, UUID conversationId) {
        if (conversations.findByIdAndTenantId(conversationId, tenantId).isEmpty())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found");
    }
}
