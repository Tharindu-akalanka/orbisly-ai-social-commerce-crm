package lk.crm.api.ai;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AiUsageFinalizationRepository extends JpaRepository<AiUsageFinalization, UUID> {
    Optional<AiUsageFinalization> findByTenantIdAndBillingPeriod(UUID tenantId, String billingPeriod);
}
