package lk.crm.api.ai;

import java.util.List;
import java.util.UUID;
import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiUsageEventRepository extends JpaRepository<AiUsageEvent, UUID> {
    List<AiUsageEvent> findTop100ByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    @Query("select coalesce(sum(e.inputUnits + e.outputUnits), 0) from AiUsageEvent e where e.tenantId = :tenantId and e.createdAt >= :since")
    long sumUnitsSince(@Param("tenantId") UUID tenantId, @Param("since") Instant since);

    @Query("select coalesce(sum(e.inputUnits), 0) from AiUsageEvent e where e.tenantId = :tenantId and e.createdAt >= :since")
    long sumInputUnitsSince(@Param("tenantId") UUID tenantId, @Param("since") Instant since);

    @Query("select coalesce(sum(e.outputUnits), 0) from AiUsageEvent e where e.tenantId = :tenantId and e.createdAt >= :since")
    long sumOutputUnitsSince(@Param("tenantId") UUID tenantId, @Param("since") Instant since);

    @Query("select coalesce(sum(e.inputUnits), 0) from AiUsageEvent e where e.tenantId = :tenantId and e.createdAt >= :start and e.createdAt < :end")
    long sumInputUnitsBetween(@Param("tenantId") UUID tenantId, @Param("start") Instant start, @Param("end") Instant end);

    @Query("select coalesce(sum(e.outputUnits), 0) from AiUsageEvent e where e.tenantId = :tenantId and e.createdAt >= :start and e.createdAt < :end")
    long sumOutputUnitsBetween(@Param("tenantId") UUID tenantId, @Param("start") Instant start, @Param("end") Instant end);
}
