package lk.crm.api.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class OutboxEventTest {
    @Test
    void retriesWithBackoffAndEventuallyMovesToDeadLetter() {
        OutboxEvent event = new OutboxEvent(UUID.randomUUID(), "TEST", "ORDER", UUID.randomUUID(), "{}");
        event.claim();
        event.markFailure("temporary provider outage", 3);
        assertThat(event.getStatus()).isEqualTo("RETRY");
        assertThat(event.getAttempts()).isEqualTo(1);
        assertThat(event.getAvailableAt()).isAfter(event.getCreatedAt());

        event.claim();
        event.markFailure("temporary provider outage", 3);
        event.claim();
        event.markFailure("permanent provider outage", 3);
        assertThat(event.getStatus()).isEqualTo("DEAD_LETTER");
        assertThat(event.getAttempts()).isEqualTo(3);
    }

    @Test
    void onlyProcessingEventsCanBeAcknowledged() {
        OutboxEvent event = new OutboxEvent(UUID.randomUUID(), "TEST", "ORDER", UUID.randomUUID(), "{}");
        assertThatThrownBy(event::markPublished).isInstanceOf(IllegalStateException.class);
        event.claim();
        event.markPublished();
        assertThat(event.getStatus()).isEqualTo("PUBLISHED");
        assertThat(event.getPublishedAt()).isNotNull();
    }

    @Test
    void allowsAStaleProcessingLeaseToBeReclaimed() {
        OutboxEvent event = new OutboxEvent(UUID.randomUUID(), "TEST", "ORDER", UUID.randomUUID(), "{}");
        event.claim();
        event.claim();
        assertThat(event.getStatus()).isEqualTo("PROCESSING");
        assertThat(event.getLockedAt()).isNotNull();
    }
}
