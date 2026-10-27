package lk.crm.api.webhook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import lk.crm.api.tenant.TenantAccessService;

@ExtendWith(MockitoExtension.class)
class WebhookInboxServiceTest {
    @Mock TenantAccessService tenantAccess;
    @Mock WebhookInboxRepository repository;

    @Test
    void retriesReturnTheDurableInboxRecord() {
        UUID tenantId = UUID.randomUUID();
        WebhookInboxEvent existing = new WebhookInboxEvent(tenantId, "TEST", "event-1", "{}");
        when(tenantAccess.currentTenantId()).thenReturn(tenantId);
        when(repository.findByTenantIdAndChannelAndExternalEventId(tenantId, "TEST", "event-1"))
                .thenReturn(Optional.of(existing));

        WebhookInboxResponse response = new WebhookInboxService(tenantAccess, repository)
                .acceptTestEvent("test", new WebhookInboxRequest("event-1", "{}"));

        assertThat(response.duplicate()).isTrue();
        assertThat(response.id()).isEqualTo(existing.getId());
    }
}
