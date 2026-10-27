package lk.crm.api.business;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BusinessProfileVersionRepository extends JpaRepository<BusinessProfileVersion, UUID> {
    List<BusinessProfileVersion> findAllByTenantIdOrderByVersionNumberDesc(UUID tenantId);
    Optional<BusinessProfileVersion> findByTenantIdAndVersionNumber(UUID tenantId, int versionNumber);
    Optional<BusinessProfileVersion> findTopByTenantIdOrderByVersionNumberDesc(UUID tenantId);
}
