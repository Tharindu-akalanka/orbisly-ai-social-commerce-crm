package lk.crm.api.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import lk.crm.api.system.CrmMetrics;

class OutboxEventServiceTest {
    @Test
    void dispatchAcknowledgesSuccessfulHandler() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        OutboxEvent event = event();
        when(repository.claimReady(100)).thenReturn(List.of(event));
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));

        int count = new OutboxEventService(repository, metrics()).dispatchBatch(100, ignored -> { });

        assertThat(count).isOne();
        assertThat(event.getStatus()).isEqualTo("PUBLISHED");
    }

    @Test
    void dispatchConvertsHandlerFailureIntoRetryState() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        OutboxEvent event = event();
        when(repository.claimReady(100)).thenReturn(List.of(event));
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));

        new OutboxEventService(repository, metrics()).dispatchBatch(100, ignored -> {
            throw new IllegalStateException("broker unavailable");
        });

        assertThat(event.getStatus()).isEqualTo("RETRY");
        assertThat(event.getLastError()).isEqualTo("broker unavailable");
    }

    private static OutboxEvent event() {
        return new OutboxEvent(UUID.randomUUID(), "TEST", "ORDER", UUID.randomUUID(), "{}");
    }
    private static CrmMetrics metrics() { return new CrmMetrics(new SimpleMeterRegistry()); }
}
