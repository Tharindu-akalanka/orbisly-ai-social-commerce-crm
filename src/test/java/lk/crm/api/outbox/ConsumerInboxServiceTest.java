package lk.crm.api.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ConsumerInboxServiceTest {
    private ConsumerInboxRepository repository;
    private ConsumerInboxService service;
    private ConsumerInboxRecord record;
    private UUID tenantId;
    private UUID eventId;

    @BeforeEach
    void setUp() {
        repository = mock(ConsumerInboxRepository.class);
        service = new ConsumerInboxService(repository);
        tenantId = UUID.randomUUID();
        eventId = UUID.randomUUID();
        record = new ConsumerInboxRecord(tenantId, eventId, "ORDER_CREATED", "{\"orderId\":\"1\"}");
        when(repository.findForUpdate(tenantId, eventId)).thenReturn(Optional.of(record));
        when(repository.save(any(ConsumerInboxRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void processesFirstDeliveryAndSkipsDuplicateReplay() throws Exception {
        var handler = mock(ConsumerInboxHandler.class);

        assertThat(service.processOnce(tenantId, eventId, "ORDER_CREATED", "{\"orderId\":\"1\"}", handler))
                .isTrue();
        assertThat(record.getStatus()).isEqualTo("PROCESSED");
        assertThat(record.getProcessedAt()).isNotNull();
        assertThat(service.processOnce(tenantId, eventId, "ORDER_CREATED", "{\"orderId\":\"1\"}", handler))
                .isFalse();
        verify(handler, times(1)).process(record);
        verify(repository, times(2)).insertIfAbsent(any(), eq(tenantId), eq(eventId), eq("ORDER_CREATED"), anyString());
    }

    @Test
    void rejectsAnEventIdReusedForDifferentContent() {
        assertThatThrownBy(() ->
                        service.processOnce(tenantId, eventId, "ORDER_CREATED", "{\"orderId\":\"2\"}", ignored -> {}))
                .isInstanceOf(ResponseStatusException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void leavesProcessingReceiptUncommittedWhenHandlerFails() {
        assertThatThrownBy(() ->
                        service.processOnce(tenantId, eventId, "ORDER_CREATED", "{\"orderId\":\"1\"}", ignored -> {
                            throw new Exception("database operation failed");
                        }))
                .isInstanceOf(Exception.class);
        assertThat(record.getStatus()).isEqualTo("PROCESSING");
        verify(repository, never()).save(any());
    }
}
