package lk.crm.api.ai;

import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiUsageFinalizationService {
    private final AiUsageFinalizationRepository finalizations;
    private final AiUsageEventRepository usageEvents;
    public AiUsageFinalizationService(AiUsageFinalizationRepository finalizations, AiUsageEventRepository usageEvents) { this.finalizations = finalizations; this.usageEvents = usageEvents; }
    @Transactional
    public AiUsageFinalization finalizePeriod(UUID tenantId, YearMonth period) {
        String key = period.toString();
        var existing = finalizations.findByTenantIdAndBillingPeriod(tenantId, key);
        if (existing.isPresent()) return existing.get();
        Instant start = period.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = period.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        long input = usageEvents.sumInputUnitsBetween(tenantId, start, end);
        long output = usageEvents.sumOutputUnitsBetween(tenantId, start, end);
        return finalizations.save(new AiUsageFinalization(tenantId, key, input, output));
    }
}
