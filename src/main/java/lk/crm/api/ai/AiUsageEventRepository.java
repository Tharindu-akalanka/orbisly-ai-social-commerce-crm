package lk.crm.api.ai;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AiUsageEventRepository extends JpaRepository<AiUsageEvent, UUID> {
    List<AiUsageEvent> findTop100ByTenantIdOrderByCreatedAtDesc(UUID tenantId);
}
