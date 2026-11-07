package lk.crm.api.outbox;

import static org.mockito.Mockito.*;

import java.util.List;
import lk.crm.api.tenant.Tenant;
import lk.crm.api.tenant.TenantRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OutboxWorkerTest {
    @Test
    void rotatesStartingTenantBetweenPollsForFairness() {
        TenantRepository tenants = mock(TenantRepository.class);
        OutboxEventDispatcher dispatcher = mock(OutboxEventDispatcher.class);
        Tenant first = new Tenant("First", "LKR");
        Tenant second = new Tenant("Second", "LKR");
        OutboxEventHandler handler = ignored -> {};
        when(tenants.findAllByStatusOrderByCreatedAtAsc("ACTIVE")).thenReturn(List.of(first, second));
        OutboxWorker worker = new OutboxWorker(tenants, dispatcher, handler, 7);

        worker.poll();
        worker.poll();

        ArgumentCaptor<java.util.UUID> tenantIds = ArgumentCaptor.forClass(java.util.UUID.class);
        verify(dispatcher, times(4)).dispatchBatch(tenantIds.capture(), eq(7), eq(handler));
        org.assertj.core.api.Assertions.assertThat(tenantIds.getAllValues())
                .containsExactly(first.getId(), second.getId(), second.getId(), first.getId());
    }
}
