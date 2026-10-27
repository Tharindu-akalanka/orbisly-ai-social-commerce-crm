package lk.crm.api.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class ConversationMessageTest {
    @Test
    void outboundDeliveryStatusAdvancesAndDoesNotMoveBackwards() {
        ConversationMessage message = new ConversationMessage(UUID.randomUUID(), UUID.randomUUID(), "TEST", "OUTBOUND", "TEXT", "hello", "[]", null);
        assertThat(message.getDeliveryStatus()).isEqualTo("QUEUED");
        message.updateDeliveryStatus("SENT");
        message.updateDeliveryStatus("DELIVERED");
        assertThat(message.getDeliveryStatus()).isEqualTo("DELIVERED");
        assertThatThrownBy(() -> message.updateDeliveryStatus("SENT")).isInstanceOf(IllegalStateException.class);
    }
}
