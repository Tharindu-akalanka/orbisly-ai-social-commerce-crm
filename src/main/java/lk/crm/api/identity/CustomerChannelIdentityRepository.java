package lk.crm.api.identity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerChannelIdentityRepository extends JpaRepository<CustomerChannelIdentity, UUID> {
    List<CustomerChannelIdentity> findAllByTenantIdAndCustomerIdOrderByCreatedAtDesc(UUID tenantId, UUID customerId);
    Optional<CustomerChannelIdentity> findByTenantIdAndChannelAndExternalIdentityId(UUID tenantId, String channel, String externalIdentityId);
}
