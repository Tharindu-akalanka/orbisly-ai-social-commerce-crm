package lk.crm.api.billing;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingEventRepository extends JpaRepository<BillingEvent, UUID> {
    Optional<BillingEvent> findByTenantIdAndProviderEventId(UUID tenantId, String providerEventId);
}
