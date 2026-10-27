package lk.crm.api.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import lk.crm.api.conversation.Conversation;
import lk.crm.api.conversation.ConversationRepository;
import lk.crm.api.tenant.TenantAccessService;
import lk.crm.api.audit.AuditEventService;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {
    @Mock TenantAccessService tenantAccess;
    @Mock ConversationRepository conversations;
    @Mock ConversationMessageRepository messages;
    @Mock AuditEventService auditEvents;

    @Test
    void externalMessageRetryReturnsExistingMessageWithoutCreatingDuplicate() {
        UUID tenantId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        Conversation conversation = new Conversation(tenantId, UUID.randomUUID(), "TEST");
        ConversationMessage existing = new ConversationMessage(tenantId, conversationId, "TEST", "INBOUND",
                "TEXT", "hello", "[]", "provider-1");
        when(tenantAccess.currentTenantId()).thenReturn(tenantId);
        when(conversations.findByIdAndTenantId(conversationId, tenantId)).thenReturn(Optional.of(conversation));
        when(messages.findByTenantIdAndChannelAndExternalMessageId(tenantId, "TEST", "provider-1"))
                .thenReturn(Optional.of(existing));

        MessageResponse response = new MessageService(tenantAccess, conversations, messages, auditEvents).create(conversationId,
                new MessageRequest("inbound", "text", "hello", null, "provider-1"));

        assertThat(response.id()).isEqualTo(existing.getId());
        verify(messages, never()).save(any());
    }
}
