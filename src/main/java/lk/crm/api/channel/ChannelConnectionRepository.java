package lk.crm.api.channel;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChannelConnectionRepository extends JpaRepository<ChannelConnection, UUID> {
    List<ChannelConnection> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);
    boolean existsByTenantIdAndProviderAndExternalAccountId(UUID tenantId, String provider, String externalAccountId);
    Optional<ChannelConnection> findByIdAndTenantId(UUID id, UUID tenantId);
}
