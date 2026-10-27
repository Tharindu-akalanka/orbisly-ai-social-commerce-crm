package lk.crm.api.conversation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class ConversationTest {
    @Test
    void newConversationStartsWithNoLabelsAndCanBeUpdated() {
        Conversation conversation = new Conversation(UUID.randomUUID(), UUID.randomUUID(), "TEST");
        assertThat(conversation.getLabels()).isEqualTo("[]");

        conversation.updateLabels("[\"priority\",\"needs_review\"]");

        assertThat(conversation.getLabels()).contains("priority", "needs_review");

        conversation.updateStatus("SNOOZED");
        assertThat(conversation.getStatus()).isEqualTo("SNOOZED");
    }
}
