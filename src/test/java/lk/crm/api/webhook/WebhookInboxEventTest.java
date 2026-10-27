package lk.crm.api.webhook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WebhookInboxEventTest {
    @Test
    void failedWebhookRetriesAndEventuallyDeadLetters() {
        WebhookInboxEvent event = new WebhookInboxEvent(UUID.randomUUID(), "TEST", "event-1", "{}");
        event.claim(); event.markFailure("temporary", 2);
        assertThat(event.getStatus()).isEqualTo("RETRY");
        event.claim(); event.markFailure("permanent", 2);
        assertThat(event.getStatus()).isEqualTo("DEAD_LETTER");
        assertThat(event.getAttempts()).isEqualTo(2);
    }

    @Test
    void processedWebhookCannotBeProcessedAgain() {
        WebhookInboxEvent event = new WebhookInboxEvent(UUID.randomUUID(), "TEST", "event-2", "{}");
        event.claim(); event.markProcessed();
        assertThat(event.getStatus()).isEqualTo("PROCESSED");
        assertThatThrownBy(event::claim).isInstanceOf(IllegalStateException.class);
    }
}
