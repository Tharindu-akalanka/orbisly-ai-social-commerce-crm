package lk.crm.api.ai;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import lk.crm.api.system.CrmMetrics;

class AiTenantControlTest {
    @Test
    void killSwitchStopsAiUsage() {
        UUID tenantId = UUID.randomUUID();
        AiTenantControlRepository controls = mock(AiTenantControlRepository.class);
        AiUsageEventRepository usage = mock(AiUsageEventRepository.class);
        when(controls.findByTenantIdForUpdate(tenantId)).thenReturn(Optional.of(new AiTenantControl(tenantId, true, true, 0)));

        assertThatThrownBy(() -> new AiTenantControlService(controls, usage, metrics()).enforce(tenantId, 1))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("AI features are temporarily disabled");
    }

    @Test
    void monthlyUnitLimitStopsNewUsageAfterExistingUsage() {
        UUID tenantId = UUID.randomUUID();
        AiTenantControlRepository controls = mock(AiTenantControlRepository.class);
        AiUsageEventRepository usage = mock(AiUsageEventRepository.class);
        when(controls.findByTenantIdForUpdate(tenantId)).thenReturn(Optional.of(new AiTenantControl(tenantId, true, false, 10)));
        when(usage.sumUnitsSince(org.mockito.ArgumentMatchers.eq(tenantId), org.mockito.ArgumentMatchers.any())).thenReturn(8L);

        assertThatThrownBy(() -> new AiTenantControlService(controls, usage, metrics()).enforce(tenantId, 3))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Monthly AI usage limit reached");
    }
    private static CrmMetrics metrics() { return new CrmMetrics(new SimpleMeterRegistry()); }
}
