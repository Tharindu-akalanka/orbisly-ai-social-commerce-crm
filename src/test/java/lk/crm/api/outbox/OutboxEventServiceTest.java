package lk.crm.api.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.system.CrmMetrics;
import lk.crm.api.tenant.TenantDatabaseContext;
import org.junit.jupiter.api.Test;

class OutboxEventServiceTest {
    @Test
    void acknowledgementDatabaseFailureIsNotConvertedIntoPublishFailure() {
        OutboxEventService outbox = mock(OutboxEventService.class);
        OutboxEvent event = event();
        when(outbox.claimBatch(event.getTenantId(), 10)).thenReturn(List.of(event));
        org.mockito.Mockito.doThrow(new IllegalStateException("database unavailable"))
                .when(outbox)
                .markPublished(event.getTenantId(), event.getId());

        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> new OutboxEventDispatcher(outbox).dispatchBatch(event.getTenantId(), 10, ignored -> {}))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("database unavailable");
        org.mockito.Mockito.verify(outbox, org.mockito.Mockito.never()).markFailed(any(), any(), any());
    }

    @Test
    void dispatchAcknowledgesSuccessfulHandler() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        OutboxEvent event = event();
        when(repository.claimReady(100)).thenReturn(List.of(event));
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));
        var tenantId = event.getTenantId();
        var databaseContext = mock(TenantDatabaseContext.class);

        var outbox = new OutboxEventService(repository, metrics(), databaseContext);
        int count = new OutboxEventDispatcher(outbox).dispatchBatch(tenantId, 100, ignored -> {});

        assertThat(count).isOne();
        assertThat(event.getStatus()).isEqualTo("PUBLISHED");
        org.mockito.Mockito.verify(databaseContext, org.mockito.Mockito.times(2))
                .setTenant(tenantId);
    }

    @Test
    void dispatchConvertsHandlerFailureIntoRetryState() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        OutboxEvent event = event();
        when(repository.claimReady(100)).thenReturn(List.of(event));
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));

        var outbox = new OutboxEventService(repository, metrics(), mock(TenantDatabaseContext.class));
        new OutboxEventDispatcher(outbox).dispatchBatch(event.getTenantId(), 100, ignored -> {
            throw new IllegalStateException("broker unavailable");
        });

        assertThat(event.getStatus()).isEqualTo("RETRY");
        assertThat(event.getLastError()).isEqualTo("broker unavailable");
    }

    private static OutboxEvent event() {
        return new OutboxEvent(UUID.randomUUID(), "TEST", "ORDER", UUID.randomUUID(), "{}");
    }

    private static CrmMetrics metrics() {
        return new CrmMetrics(new SimpleMeterRegistry());
    }
}
